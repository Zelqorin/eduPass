
"""Workflow-triggered notifications for EduPass permission requests.

This module reuses the existing notification infrastructure
(``notification_service.send_push_notification``, Firebase via
``core.firebase``, the ``notifications`` and ``device_tokens`` tables) to
send automatic push notifications when a permission request moves through
the approval workflow.

No approval workflow logic is modified. No Firebase code is rebuilt.
No authentication code is changed.

Event identifiers (TASK 8):
- permission_submitted
- permission_forwarded_to_hod
- permission_forwarded_to_principal
- permission_approved
- permission_rejected

Each notification row stores ``event_type`` and ``request_id`` (added by
migration 012) and a unique index prevents duplicate delivery for the same
(user, event, request) triple.
"""

import logging

from app.core.config import settings
from app.core.supabase import admin_supabase
from app.services.notification_service import send_push_notification

logger = logging.getLogger(__name__)

# Event identifiers used as notification event_type values.
EVENT_SUBMITTED = "permission_submitted"
EVENT_FORWARDED_TO_HOD = "permission_forwarded_to_hod"
EVENT_FORWARDED_TO_PRINCIPAL = "permission_forwarded_to_principal"
EVENT_APPROVED = "permission_approved"
EVENT_REJECTED = "permission_rejected"

# FCM data keys included in every workflow push so Android can navigate.
DATA_REQUEST_ID = "request_id"
DATA_EVENT_TYPE = "event_type"


def _fcm_data(request_id: str | None, event_type: str | None, extra: dict | None = None) -> dict:
    """Build the FCM data payload for a workflow notification."""
    data: dict = {}
    if request_id:
        data[DATA_REQUEST_ID] = request_id
    if event_type:
        data[DATA_EVENT_TYPE] = event_type
    if extra:
        data.update(extra)
    return data


def _persist_notification(
    user_id: str,
    event_type: str,
    request_id: str | None,
    title: str,
    message: str,
    data: dict | None = None,
) -> bool:
    """Insert a workflow notification row.

    Returns True if the row was inserted, False if a duplicate already exists
    (unique index on (user_id, event_type, request_id)) or the insert failed
    for a duplicate-reason. Other exceptions propagate.
    """
    payload: dict = {
        "user_id": user_id,
        "event_type": event_type,
        "request_id": request_id,
        "title": title,
        "message": message,
        "is_read": False,
        "data": data or {},
    }

    try:
        result = admin_supabase.table("notifications").insert(payload).execute()
        return bool(result.data)
    except Exception as error:
        # PostgreSQL unique violation (23505): duplicate notification already
        # exists for this (user, event, request). Skip silently.
        if getattr(error, "code", None) == "23505":
            logger.info(
                "Duplicate workflow notification skipped: user=%s event=%s request=%s",
                user_id,
                event_type,
                request_id,
            )
            return False
        raise


def notify_workflow_event(
    user_id: str,
    event_type: str,
    request_id: str | None,
    title: str,
    message: str,
    fcm_extra: dict | None = None,
    db_extra: dict | None = None,
    send_fcm: bool = True,
    force_fcm: bool = False,
) -> dict:
    """Persist and deliver a single workflow notification.

    Duplicate prevention: if a notification row with the same
    (user_id, event_type, request_id) already exists, FCM is not retried and
    the result reports ``skipped=True`` with ``reason="duplicate"`` -- unless
    ``force_fcm`` is True, in which case persistence is skipped and only FCM
    is delivered (used for deferred FCM delivery from background tasks).

    FCM failure is logged and does not raise: the notification row remains in
    Supabase so the user sees it on next app open, and the calling workflow
    operation is not broken.

    Returns a delivery summary dict:
        {"persisted": bool, "sent": int, "failed": int, "skipped": bool, "reason": str | None}

    Persistence is independent of WORKFLOW_NOTIFICATIONS_ENABLED: the
    notification row is always written (subject to deduplication). The flag
    gates only FCM delivery.
    """
    # Skip persistence when force_fcm is True (background task sends FCM only).
    if not force_fcm:
        # Prevent duplicate notifications for the same (user, event, request).
        existing = (
            admin_supabase.table("notifications")
            .select("id")
            .eq("user_id", user_id)
            .eq("event_type", event_type)
            .eq("request_id", request_id)
            .maybe_single()
            .execute()
        )
        # Guard against None response object or None .data (no matching row).
        if existing is not None and getattr(existing, "data", None):
            return {
                "persisted": False,
                "sent": 0,
                "failed": 0,
                "skipped": True,
                "reason": "duplicate",
            }

        # Persist the notification row.
        persisted = _persist_notification(
            user_id=user_id,
            event_type=event_type,
            request_id=request_id,
            title=title,
            message=message,
            data=db_extra or {},
        )
        if not persisted:
            # Another request inserted the same row between our check and
            # insert. Treat as a duplicate.
            return {
                "persisted": False,
                "sent": 0,
                "failed": 0,
                "skipped": True,
                "reason": "duplicate",
            }
    else:
        persisted = False

    # Skip FCM delivery when send_fcm is False (synchronous persistence path;
    # FCM is deferred to a background task).
    if not send_fcm:
        return {
            "persisted": persisted,
            "sent": 0,
            "failed": 0,
            "skipped": True,
            "reason": "fcm_deferred",
        }

    # Deliver via FCM through the existing notification service (gated by flag).
    fcm_payload = _fcm_data(
        request_id=request_id,
        event_type=event_type,
        extra=fcm_extra,
    )
    if settings.WORKFLOW_NOTIFICATIONS_ENABLED:
        try:
            delivery = send_push_notification(
                user_id=user_id,
                title=title,
                message=message,
                data=fcm_payload or None,
            )
        except Exception:
            # send_push_notification is designed not to raise, but defend anyway.
            logger.exception(
                "FCM delivery raised unexpectedly for user=%s event=%s request=%s",
                user_id,
                event_type,
                request_id,
            )
            delivery = {
                "sent": 0,
                "failed": 0,
                "skipped": True,
                "reason": "fcm_exception",
            }
    else:
        delivery = {
            "sent": 0,
            "failed": 0,
            "skipped": True,
            "reason": "feature_flag_disabled",
        }

    return {
        "persisted": persisted,
        "sent": delivery.get("sent", 0),
        "failed": delivery.get("failed", 0),
        "skipped": delivery.get("skipped", False),
        "reason": delivery.get("reason"),
    }


# ---------------------------------------------------------------------------
# Recipient resolution (TASK 6)
# ---------------------------------------------------------------------------

def resolve_student_profile(request_id: str) -> dict | None:
    """Resolve the student profile for a permission request."""
    request_result = (
        admin_supabase.table("permission_requests")
        .select("student_id")
        .eq("id", request_id)
        .maybe_single()
        .execute()
    )
    if not request_result.data:
        return None
    student_id = request_result.data["student_id"]

    profile_result = (
        admin_supabase.table("profiles")
        .select("id, full_name, college_id, role, department_id, is_active")
        .eq("id", student_id)
        .maybe_single()
        .execute()
    )
    return profile_result.data


def resolve_section_coordinators(request_id: str) -> list[dict]:
    """Resolve faculty assigned to the request's section (TASK 6).

    Uses the actual faculty-section assignment for the request's section.
    Never broadcasts to all faculty sharing a role.
    """
    request_result = (
        admin_supabase.table("permission_requests")
        .select("section_id")
        .eq("id", request_id)
        .maybe_single()
        .execute()
    )
    if not request_result.data:
        return []
    section_id = request_result.data["section_id"]

    assignments = (
        admin_supabase.table("faculty_section_assignments")
        .select("faculty_id")
        .eq("section_id", section_id)
        .execute()
    ).data or []
    if not assignments:
        return []

    faculty_ids = [a["faculty_id"] for a in assignments]

    profiles = (
        admin_supabase.table("profiles")
        .select("id, full_name, college_id, role, department_id, is_active")
        .in_("id", faculty_ids)
        .eq("is_active", True)
        .eq("role", "faculty")
        .execute()
    ).data or []

    return profiles


def resolve_hod_for_request(request_id: str) -> list[dict]:
    """Resolve the HOD of the student's department for a request (TASK 6).

    Walks: permission_requests -> sections.department_id -> profiles
    where role='hod' and department_id matches. Never notifies HODs of
    unrelated departments.
    """
    request_result = (
        admin_supabase.table("permission_requests")
        .select("section_id")
        .eq("id", request_id)
        .maybe_single()
        .execute()
    )
    if not request_result.data:
        return []
    section_id = request_result.data["section_id"]

    section = (
        admin_supabase.table("sections")
        .select("department_id")
        .eq("id", section_id)
        .maybe_single()
        .execute()
    ).data
    if not section:
        return []
    department_id = section["department_id"]

    hods = (
        admin_supabase.table("profiles")
        .select("id, full_name, college_id, role, department_id, is_active")
        .eq("department_id", department_id)
        .eq("role", "hod")
        .eq("is_active", True)
        .execute()
    ).data or []

    return hods


def resolve_principals() -> list[dict]:
    """Resolve institution principals (TASK 6).

    Queries existing profiles with role='principal'. No hardcoded IDs.
    """
    principals = (
        admin_supabase.table("profiles")
        .select("id, full_name, college_id, role, department_id, is_active")
        .eq("role", "principal")
        .eq("is_active", True)
        .execute()
    ).data or []

    return principals


# ---------------------------------------------------------------------------
# Event-specific notification functions (TASKS 1-5)
# ---------------------------------------------------------------------------

def notify_submission(
    request: dict,
    actor: dict | None = None,
    send_fcm: bool = True,
    force_fcm: bool = False,
) -> list[dict]:
    """TASK 1 — Student submits a permission request.

    - Notify student: request submitted successfully.
    - Notify assigned coordinator(s): new permission request requires review.

    ``request`` is a permission_requests row (must include id, student_id,
    section_id).

    When ``send_fcm`` is False, notification rows are persisted but FCM
    delivery is deferred (intended for background task execution after the
    HTTP response has been returned).
    """
    request_id = request["id"]
    student_id = request["student_id"]

    student = resolve_student_profile(request_id)
    student_name = student.get("full_name", "a student") if student else "a student"

    results: list[dict] = []

    # 1a. Notify the student.
    results.append(
        notify_workflow_event(
            user_id=student_id,
            event_type=EVENT_SUBMITTED,
            request_id=request_id,
            title="Permission Request Submitted",
            message="Your permission request has been submitted successfully.",
            fcm_extra=None,
            db_extra={"student_name": student_name},
            send_fcm=send_fcm,
            force_fcm=force_fcm,
        )
    )

    # 1b. Notify section coordinator(s).
    coordinators = resolve_section_coordinators(request_id)
    for coord in coordinators:
        results.append(
            notify_workflow_event(
                user_id=coord["id"],
                event_type=EVENT_SUBMITTED,
                request_id=request_id,
                title="New Permission Request Requires Review",
                message=f"A new permission request from {student_name} requires your review.",
                fcm_extra=None,
                db_extra={"student_name": student_name, "coordinator_id": coord["id"]},
                send_fcm=send_fcm,
                force_fcm=force_fcm,
            )
        )

    return results


def notify_coordinator_approval(request: dict, actor: dict) -> list[dict]:
    """TASK 2 — Coordinator (faculty) approves.

    - Notify student: request approved by coordinator, forwarded to HOD.
    - Notify relevant HOD: new request awaiting approval.

    ``actor`` is the approving faculty profile.
    """
    request_id = request["id"]
    student_id = request["student_id"]
    actor_name = actor.get("full_name", "a coordinator")

    student = resolve_student_profile(request_id)
    student_name = student.get("full_name", "a student") if student else "a student"

    results: list[dict] = []

    # 2a. Notify the student.
    results.append(
        notify_workflow_event(
            user_id=student_id,
            event_type=EVENT_FORWARDED_TO_HOD,
            request_id=request_id,
            title="Request Approved by Coordinator",
            message=(
                f"Your request has been approved by {actor_name} and forwarded "
                "to the HOD."
            ),
            fcm_extra=None,
            db_extra={"actor_name": actor_name, "actor_role": "coordinator"},
        )
    )

    # 2b. Notify the HOD of the student's department.
    hods = resolve_hod_for_request(request_id)
    for hod in hods:
        results.append(
            notify_workflow_event(
                user_id=hod["id"],
                event_type=EVENT_FORWARDED_TO_HOD,
                request_id=request_id,
                title="New Request Awaiting Your Approval",
                message=(
                    f"A permission request from {student_name} is awaiting "
                    "your approval."
                ),
                fcm_extra=None,
                db_extra={
                    "actor_name": actor_name,
                    "actor_role": "coordinator",
                    "student_name": student_name,
                    "hod_id": hod["id"],
                },
            )
        )

    return results


def notify_hod_approval(request: dict, actor: dict) -> list[dict]:
    """TASK 3 — HOD approves.

    - Notify student: request approved by HOD, forwarded to Principal.
    - Notify relevant Principal: new request awaiting approval.

    ``actor`` is the approving HOD profile.
    """
    request_id = request["id"]
    student_id = request["student_id"]
    actor_name = actor.get("full_name", "the HOD")

    student = resolve_student_profile(request_id)
    student_name = student.get("full_name", "a student") if student else "a student"

    results: list[dict] = []

    # 3a. Notify the student.
    results.append(
        notify_workflow_event(
            user_id=student_id,
            event_type=EVENT_FORWARDED_TO_PRINCIPAL,
            request_id=request_id,
            title="Request Approved by HOD",
            message=(
                f"Your request has been approved by {actor_name} (HOD) and "
                "forwarded to the Principal."
            ),
            fcm_extra=None,
            db_extra={"actor_name": actor_name, "actor_role": "hod"},
        )
    )

    # 3b. Notify the Principal.
    principals = resolve_principals()
    for principal in principals:
        results.append(
            notify_workflow_event(
                user_id=principal["id"],
                event_type=EVENT_FORWARDED_TO_PRINCIPAL,
                request_id=request_id,
                title="New Request Awaiting Your Approval",
                message=(
                    f"A permission request from {student_name} is awaiting "
                    "your approval."
                ),
                fcm_extra=None,
                db_extra={
                    "actor_name": actor_name,
                    "actor_role": "hod",
                    "student_name": student_name,
                    "principal_id": principal["id"],
                },
            )
        )

    return results


def notify_principal_approval(request: dict, pass_code: str | None = None) -> list[dict]:
    """TASK 4 — Principal approves.

    - Notify student: permission approved and digital pass available.
    - Notification is sent only after the digital pass is successfully
      generated (the caller invokes this after the RPC returns
      ``status == "approved"``, which means the pass row was inserted).

    ``pass_code`` is included in the payload for client reference.
    """
    request_id = request["id"]
    student_id = request["student_id"]

    student = resolve_student_profile(request_id)
    student_name = student.get("full_name", "a student") if student else "a student"

    db_extra: dict = {"pass_available": True}
    fcm_extra: dict = {}
    if pass_code:
        db_extra["pass_code"] = pass_code
        fcm_extra["pass_code"] = pass_code

    return [
        notify_workflow_event(
            user_id=student_id,
            event_type=EVENT_APPROVED,
            request_id=request_id,
            title="Permission Approved — Digital Pass Available",
            message=(
                f"Your permission request has been fully approved. Your "
                "digital pass is ready."
            ),
            fcm_extra=fcm_extra or None,
            db_extra=db_extra,
        )
    ]


def notify_rejection(request: dict, actor: dict, reason: str | None) -> list[dict]:
    """TASK 5 — Any approval authority rejects.

    - Notify student immediately.
    - Include rejecting authority and rejection reason.
    - No further approval notifications are generated (the RPC already set
      status='rejected', so the workflow ends here).
    """
    request_id = request["id"]
    student_id = request["student_id"]
    actor_name = actor.get("full_name", "an authority")

    student = resolve_student_profile(request_id)
    student_name = student.get("full_name", "a student") if student else "a student"

    reason_text = reason or "No reason provided"

    return [
        notify_workflow_event(
            user_id=student_id,
            event_type=EVENT_REJECTED,
            request_id=request_id,
            title="Permission Request Rejected",
            message=(
                f"Your permission request was rejected by {actor_name}. "
                f"Reason: {reason_text}"
            ),
            fcm_extra=None,
            db_extra={
                "actor_name": actor_name,
                "actor_role": actor.get("role"),
                "rejection_reason": reason_text,
            },
        )
    ]
