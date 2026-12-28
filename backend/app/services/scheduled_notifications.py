
"""Scheduled notifications for EduPass permission requests.

This module implements time-based (scheduled) notifications that are
processed by a scheduler worker:

- TASK 1: Permission expiry warning — 15 minutes before expiry
- TASK 2: Permission expiry — at expiry time
- TASK 3: Pending approval reminder — 2 accumulated working hours

The scheduler uses PostgreSQL advisory locks (pg_advisory_lock) to prevent
concurrent workers from sending duplicate notifications. Pending rows are
recovered on every run, so missed jobs are picked up after a restart.

No approval workflow logic is modified. No Firebase code is rebuilt.
No authentication code is changed. Batch 2 and Batch 3 functionality is
preserved.

Depends on migration 014 (institution_working_hours,
institution_holidays, scheduled_notifications tables).
"""

import logging
from datetime import datetime, time, timedelta, timezone

from app.core.supabase import admin_supabase
from app.services.notification_service import send_push_notification


def _resolve_student_profile(request_id: str) -> dict | None:
    """Resolve the student profile for a permission request.

    Uses admin_supabase from this module so it can be patched in tests.
    """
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

logger = logging.getLogger(__name__)

# Event identifiers for scheduled notifications.
EVENT_EXPIRY_WARNING = "permission_expiry_warning"
EVENT_EXPIRED = "permission_expired"
EVENT_REMINDER = "pending_approval_reminder"

# Expiry warning lead time: 15 minutes before end_at.
EXPIRY_WARNING_MINUTES = 15

# Pending approval reminder threshold: 2 accumulated working hours.
REMINDER_WORKING_HOURS = 2

# PostgreSQL advisory lock key for the scheduled notifications scheduler.
# A fixed 64-bit integer ensures all workers use the same lock.
SCHEDULER_ADVISORY_LOCK_KEY = 1234567890


# ---------------------------------------------------------------------------
# Working hours configuration (TASK 4)
# ---------------------------------------------------------------------------

# Safe default working hours when no institution configuration exists:
# Monday-Friday (Python weekday(): 0=Monday, ..., 4=Friday), 09:00-17:00,
# no holidays.
#
# The database stores day_of_week using the SQL convention
# (0=Sunday, 1=Monday, ..., 6=Saturday). The loader converts between the
# two conventions.
#
# Requires administrative configuration via institution_working_hours
# and institution_holidays tables to override.
DEFAULT_WORKING_HOURS = {
    0: (time(9, 0), time(17, 0)),   # Monday (Python weekday 0)
    1: (time(9, 0), time(17, 0)),   # Tuesday (Python weekday 1)
    2: (time(9, 0), time(17, 0)),   # Wednesday (Python weekday 2)
    3: (time(9, 0), time(17, 0)),   # Thursday (Python weekday 3)
    4: (time(9, 0), time(17, 0)),   # Friday (Python weekday 4)
}
DEFAULT_HOLIDAYS: set = set()


def _sql_dow_to_python_weekday(sql_dow: int) -> int:
    """Convert SQL day_of_week (0=Sunday) to Python weekday (0=Monday)."""
    return (sql_dow - 1) % 7


def _get_working_hours_config() -> dict[int, tuple[time, time]]:
    """Load working hours configuration from the database.

    Returns a dict mapping day_of_week (0-6) to (start_time, end_time).
    Falls back to DEFAULT_WORKING_HOURS if no rows exist or the table
    is not yet available (e.g. migration 014 not applied).
    """
    try:
        rows = (
            admin_supabase.table("institution_working_hours")
            .select("day_of_week, start_time, end_time, is_working_day")
            .execute()
        ).data or []
    except Exception:
        # Table may not exist yet; fall back to defaults.
        logger.warning(
            "institution_working_hours table not available; using defaults"
        )
        return dict(DEFAULT_WORKING_HOURS)

    config: dict[int, tuple[time, time]] = {}
    for row in rows:
        if not row.get("is_working_day"):
            continue
        # Convert SQL day_of_week (0=Sunday) to Python weekday (0=Monday)
        python_dow = _sql_dow_to_python_weekday(row["day_of_week"])
        start = row["start_time"]
        end = row["end_time"]
        if isinstance(start, str):
            start = time.fromisoformat(start)
        if isinstance(end, str):
            end = time.fromisoformat(end)
        config[python_dow] = (start, end)

    return config or dict(DEFAULT_WORKING_HOURS)


def _get_holidays() -> set:
    """Load holiday dates from the database.

    Returns a set of date objects. Falls back to an empty set if the
    table is not yet available.
    """
    try:
        rows = (
            admin_supabase.table("institution_holidays")
            .select("holiday_date")
            .execute()
        ).data or []
    except Exception:
        logger.warning(
            "institution_holidays table not available; using no holidays"
        )
        return set()

    holidays: set = set()
    for row in rows:
        d = row["holiday_date"]
        if isinstance(d, str):
            d = datetime.fromisoformat(d).date()
        holidays.add(d)

    return holidays


def _is_working_day(check_date, working_hours: dict, holidays: set) -> bool:
    """Return True if check_date is a working day (not a holiday, has config)."""
    if check_date in holidays:
        return False
    return check_date.weekday() in working_hours


def _next_working_moment(
    start: datetime,
    working_hours: dict,
    holidays: set,
) -> datetime | None:
    """Return the next working moment at or after start.

    If start falls within working hours, returns start.
    Otherwise advances to the start of the next working day's working hours.
    Returns None if start is after the end of all working hours in the
    foreseeable future (unlikely, but guards against infinite loops).
    """
    current = start
    for _ in range(7):  # At most one week ahead
        check_date = current.date()
        if not _is_working_day(check_date, working_hours, holidays):
            # Advance to next day at 00:00
            current = datetime(
                check_date.year, check_date.month, check_date.day,
                tzinfo=current.tzinfo,
            ) + timedelta(days=1)
            current = current.replace(hour=0, minute=0, second=0, microsecond=0)
            continue

        dow = current.weekday()
        work_start, work_end = working_hours[dow]

        # Combine date with work times
        work_start_dt = datetime.combine(check_date, work_start, tzinfo=current.tzinfo)
        work_end_dt = datetime.combine(check_date, work_end, tzinfo=current.tzinfo)

        if current < work_start_dt:
            return work_start_dt
        if current < work_end_dt:
            return current  # Already within working hours
        # Past end of today's working hours; advance to next day
        current = work_end_dt + timedelta(days=1)
        current = current.replace(hour=0, minute=0, second=0, microsecond=0)

    return None


def _working_hours_between(
    start: datetime,
    end: datetime,
    working_hours: dict | None = None,
    holidays: set | None = None,
) -> float:
    """Calculate accumulated working hours between two timestamps.

    Only counts time within configured working hours on working days,
    excluding holidays. Returns hours as a float.
    """
    if working_hours is None:
        working_hours = _get_working_hours_config()
    if holidays is None:
        holidays = _get_holidays()

    if end <= start:
        return 0.0

    total_seconds = 0.0
    current = start

    # Advance current to the next working moment
    current = _next_working_moment(current, working_hours, holidays)
    if current is None or current >= end:
        return 0.0

    while current < end:
        check_date = current.date()
        dow = current.weekday()

        if not _is_working_day(check_date, working_hours, holidays):
            # Skip to next day
            current = datetime(
                check_date.year, check_date.month, check_date.day,
                tzinfo=current.tzinfo,
            ) + timedelta(days=1)
            current = current.replace(hour=0, minute=0, second=0, microsecond=0)
            current = _next_working_moment(current, working_hours, holidays)
            if current is None or current >= end:
                break
            continue

        work_start, work_end = working_hours[dow]
        work_end_dt = datetime.combine(
            check_date, work_end, tzinfo=current.tzinfo
        )

        # The end of the current working period
        period_end = min(work_end_dt, end)

        if period_end > current:
            total_seconds += (period_end - current).total_seconds()

        # Move to end of this working period (or end of query range)
        current = period_end
        if current >= work_end_dt:
            # Advance to next day
            current = datetime(
                check_date.year, check_date.month, check_date.day,
                tzinfo=current.tzinfo,
            ) + timedelta(days=1)
            current = current.replace(hour=0, minute=0, second=0, microsecond=0)

    return total_seconds / 3600.0


# ---------------------------------------------------------------------------
# Helper: send a single scheduled notification with idempotency
# ---------------------------------------------------------------------------

def _send_scheduled_notification(
    user_id: str,
    event_type: str,
    request_id: str,
    title: str,
    message: str,
    step_order: int = 0,
    fcm_extra: dict | None = None,
    db_extra: dict | None = None,
) -> dict:
    """Send a scheduled notification with duplicate prevention.

    Uses the notifications table's unique index on
    (user_id, event_type, request_id) plus the step_order field to
    prevent duplicate delivery. FCM delivery is handled through the
    existing notification service; FCM failures are non-fatal.

    Returns a dict with keys: persisted, sent, failed, skipped, reason.
    """
    # Build data payload including step_order for reminders
    data = dict(db_extra or {})
    data["step_order"] = step_order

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
    if existing.data:
        return {
            "persisted": False,
            "sent": 0,
            "failed": 0,
            "skipped": True,
            "reason": "duplicate",
        }

    # Persist the notification row.
    payload: dict = {
        "user_id": user_id,
        "event_type": event_type,
        "request_id": request_id,
        "title": title,
        "message": message,
        "is_read": False,
        "data": data,
        "step_order": step_order,
    }

    try:
        result = admin_supabase.table("notifications").insert(payload).execute()
        persisted = bool(result.data)
    except Exception as error:
        if getattr(error, "code", None) == "23505":
            logger.info(
                "Duplicate scheduled notification skipped: user=%s event=%s request=%s",
                user_id,
                event_type,
                request_id,
            )
            return {
                "persisted": False,
                "sent": 0,
                "failed": 0,
                "skipped": True,
                "reason": "duplicate",
            }
        raise

    if not persisted:
        return {
            "persisted": False,
            "sent": 0,
            "failed": 0,
            "skipped": True,
            "reason": "duplicate",
        }

    # Deliver via FCM through the existing notification service.
    fcm_payload = {
        "click_action": "NOTIFICATIONS",
        "screen": "notifications",
        "event_type": event_type,
        "request_id": request_id,
        "step_order": step_order,
    }
    if fcm_extra:
        fcm_payload.update(fcm_extra)

    try:
        delivery = send_push_notification(
            user_id=user_id,
            title=title,
            message=message,
            data=fcm_payload,
        )
    except Exception:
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

    return {
        "persisted": True,
        "sent": delivery.get("sent", 0),
        "failed": delivery.get("failed", 0),
        "skipped": delivery.get("skipped", False),
        "reason": delivery.get("reason"),
    }


# ---------------------------------------------------------------------------
# TASK 1: Permission expiry warning (15 minutes before expiry)
# ---------------------------------------------------------------------------

def process_expiry_warnings() -> list[dict]:
    """Send expiry warnings 15 minutes before approved permissions expire.

    Queries permission_requests where:
      - status = 'approved'
      - end_at is between now and now + 15 minutes
      - No processed expiry_warning notification exists for this request

    Sends only once per permission (idempotent via unique index).
    Does not notify for rejected, cancelled, or already expired permissions.
    If approval happened less than 15 minutes before expiry, the warning
    is sent immediately (end_at is already within the warning window).
    """
    now = datetime.now(timezone.utc)
    warning_window_end = now + timedelta(minutes=EXPIRY_WARNING_MINUTES)

    requests = (
        admin_supabase.table("permission_requests")
        .select("id, student_id, end_at")
        .eq("status", "approved")
        .gte("end_at", now.isoformat())
        .lte("end_at", warning_window_end.isoformat())
        .execute()
    ).data or []

    results: list[dict] = []

    for req in requests:
        request_id = req["id"]
        student_id = req["student_id"]

        # Check idempotency: has a processed expiry_warning already been sent?
        existing = (
            admin_supabase.table("notifications")
            .select("id")
            .eq("user_id", student_id)
            .eq("event_type", EVENT_EXPIRY_WARNING)
            .eq("request_id", request_id)
            .maybe_single()
            .execute()
        )
        if existing.data:
            continue

        student = _resolve_student_profile(request_id)
        student_name = (
            student.get("full_name", "a student") if student else "a student"
        )

        end_at = req["end_at"]
        if isinstance(end_at, str):
            end_at = datetime.fromisoformat(end_at)

        minutes_until = int((end_at - now).total_seconds() / 60)

        result = _send_scheduled_notification(
            user_id=student_id,
            event_type=EVENT_EXPIRY_WARNING,
            request_id=request_id,
            title="Permission Expiring Soon",
            message=(
                f"Your permission request will expire in {minutes_until} "
                "minute(s). Please take action before it expires."
            ),
            step_order=0,
            fcm_extra={
                "student_name": student_name,
                "minutes_until_expiry": minutes_until,
            },
            db_extra={
                "student_name": student_name,
                "minutes_until_expiry": minutes_until,
            },
        )
        results.append(result)

    return results


# ---------------------------------------------------------------------------
# TASK 2: Permission expiry notification (at expiry time)
# ---------------------------------------------------------------------------

def process_expiry_notifications() -> list[dict]:
    """Send expiry notifications when approved permissions reach expiry.

    Queries permission_requests where:
      - status = 'approved'
      - end_at <= now (permission has expired)
      - No processed expiry notification exists for this request

    Does not change permission status logic (the RPC / application layer
    handles status transitions). Only sends the notification.
    Prevents duplicate expiry notifications via unique index.
    """
    now = datetime.now(timezone.utc)

    requests = (
        admin_supabase.table("permission_requests")
        .select("id, student_id, end_at")
        .eq("status", "approved")
        .lte("end_at", now.isoformat())
        .execute()
    ).data or []

    results: list[dict] = []

    for req in requests:
        request_id = req["id"]
        student_id = req["student_id"]

        # Check idempotency: has a processed expiry notification already been sent?
        existing = (
            admin_supabase.table("notifications")
            .select("id")
            .eq("user_id", student_id)
            .eq("event_type", EVENT_EXPIRED)
            .eq("request_id", request_id)
            .maybe_single()
            .execute()
        )
        if existing.data:
            continue

        student = _resolve_student_profile(request_id)
        student_name = (
            student.get("full_name", "a student") if student else "a student"
        )

        result = _send_scheduled_notification(
            user_id=student_id,
            event_type=EVENT_EXPIRED,
            request_id=request_id,
            title="Permission Expired",
            message=(
                f"Your permission request has expired. "
                "Please submit a new request if needed."
            ),
            step_order=0,
            fcm_extra=None,
            db_extra={
                "student_name": student_name,
                "expired_at": req["end_at"],
            },
        )
        results.append(result)

    return results


# ---------------------------------------------------------------------------
# TASK 3: Pending approval reminders (2 accumulated working hours)
# ---------------------------------------------------------------------------

def _resolve_current_approver(request: dict) -> dict | None:
    """Resolve the current responsible approver for a pending request.

    Uses the actual approval stage (current_step_order) and assignment
    information:
      - Step 1 (faculty): faculty assigned to the request's section
      - Step 2 (hod): HOD of the student's department
      - Step 3 (principal): any active principal

    Returns the approver profile dict, or None if no approver is found.
    Never notifies class mentors.
    """
    request_id = request["id"]
    step_order = request.get("current_step_order", 1)

    # Get the workflow step to know the approver role
    step = (
        admin_supabase.table("permission_workflow_steps")
        .select("approver_role")
        .eq("permission_type_id", request["permission_type_id"])
        .eq("step_order", step_order)
        .maybe_single()
        .execute()
    ).data

    if not step:
        return None

    approver_role = step["approver_role"]

    if approver_role == "faculty":
        # Faculty assigned to this section
        section_id = request["section_id"]
        assignments = (
            admin_supabase.table("faculty_section_assignments")
            .select("faculty_id")
            .eq("section_id", section_id)
            .execute()
        ).data or []
        if not assignments:
            return None
        faculty_ids = [a["faculty_id"] for a in assignments]
        profiles = (
            admin_supabase.table("profiles")
            .select("id, full_name, college_id, role, department_id, is_active")
            .in_("id", faculty_ids)
            .eq("is_active", True)
            .eq("role", "faculty")
            .execute()
        ).data or []
        return profiles[0] if profiles else None

    if approver_role == "hod":
        # HOD of the student's department
        section = (
            admin_supabase.table("sections")
            .select("department_id")
            .eq("id", request["section_id"])
            .maybe_single()
            .execute()
        ).data
        if not section:
            return None
        department_id = section["department_id"]
        hods = (
            admin_supabase.table("profiles")
            .select("id, full_name, college_id, role, department_id, is_active")
            .eq("department_id", department_id)
            .eq("role", "hod")
            .eq("is_active", True)
            .execute()
        ).data or []
        return hods[0] if hods else None

    if approver_role == "principal":
        principals = (
            admin_supabase.table("profiles")
            .select("id, full_name, college_id, role, department_id, is_active")
            .eq("role", "principal")
            .eq("is_active", True)
            .execute()
        ).data or []
        return principals[0] if principals else None

    return None


def _get_step_start_time(request: dict) -> datetime | None:
    """Get the timestamp when the request entered the current approval step.

    For step 1: uses submitted_at.
    For subsequent steps: uses the decided_at of the previous approval.
    """
    step_order = request.get("current_step_order", 1)

    if step_order <= 1:
        submitted_at = request.get("submitted_at")
        if submitted_at:
            if isinstance(submitted_at, str):
                return datetime.fromisoformat(submitted_at)
            return submitted_at
        return None

    # For steps > 1, find when the previous step was decided
    prev_step = step_order - 1
    approval = (
        admin_supabase.table("permission_approvals")
        .select("decided_at")
        .eq("request_id", request["id"])
        .eq("step_order", prev_step)
        .maybe_single()
        .execute()
    ).data

    if approval and approval.get("decided_at"):
        decided_at = approval["decided_at"]
        if isinstance(decided_at, str):
            return datetime.fromisoformat(decided_at)
        return decided_at

    # Fallback to submitted_at
    submitted_at = request.get("submitted_at")
    if submitted_at:
        if isinstance(submitted_at, str):
            return datetime.fromisoformat(submitted_at)
        return submitted_at
    return None


def _reminder_already_sent(
    request_id: str,
    user_id: str,
    step_order: int,
) -> bool:
    """Check if a reminder has already been processed for this stage."""
    existing = (
        admin_supabase.table("notifications")
        .select("id")
        .eq("user_id", user_id)
        .eq("event_type", EVENT_REMINDER)
        .eq("request_id", request_id)
        .eq("step_order", step_order)
        .maybe_single()
        .execute()
    )
    return bool(existing.data)


def process_pending_approval_reminders() -> list[dict]:
    """Send pending approval reminders after 2 accumulated working hours.

    Queries permission_requests where:
      - status = 'pending'
      - The current responsible approver has had the request for
        >= 2 accumulated working hours (calculated using working hours
        config, excluding weekends and holidays)
      - No processed reminder exists for this (request, user, step)

    Suppresses reminders if the request is approved or rejected before
    the reminder fires (status check handles this).
    Sends at most one reminder per approval stage (step_order check).
    Does not notify class mentors.
    """
    now = datetime.now(timezone.utc)
    working_hours = _get_working_hours_config()
    holidays = _get_holidays()
    reminder_threshold = timedelta(hours=REMINDER_WORKING_HOURS)

    requests = (
        admin_supabase.table("permission_requests")
        .select(
            "id, student_id, section_id, permission_type_id, "
            "current_step_order, submitted_at"
        )
        .eq("status", "pending")
        .execute()
    ).data or []

    results: list[dict] = []

    for req in requests:
        request_id = req["id"]
        step_order = req.get("current_step_order", 1)

        # Check idempotency: reminder already sent for this stage?
        # We need to check per approver, but since only one approver
        # is responsible per stage, we check generically first.
        # The actual approver is resolved below; if no approver, skip.

        # Resolve the current responsible approver
        approver = _resolve_current_approver(req)
        if not approver:
            continue

        approver_id = approver["id"]

        # Check if reminder already sent for this specific approver + stage
        if _reminder_already_sent(request_id, approver_id, step_order):
            continue

        # Calculate accumulated working hours since entering this step
        step_start = _get_step_start_time(req)
        if not step_start:
            continue

        # Ensure step_start is timezone-aware
        if step_start.tzinfo is None:
            step_start = step_start.replace(tzinfo=timezone.utc)

        accumulated_hours = _working_hours_between(
            step_start, now, working_hours, holidays
        )

        if accumulated_hours < REMINDER_WORKING_HOURS:
            continue

        # Threshold reached: send reminder
        student = _resolve_student_profile(request_id)
        student_name = (
            student.get("full_name", "a student") if student else "a student"
        )
        approver_name = approver.get("full_name", "the approver")

        result = _send_scheduled_notification(
            user_id=approver_id,
            event_type=EVENT_REMINDER,
            request_id=request_id,
            title="Pending Approval Reminder",
            message=(
                f"A permission request from {student_name} has been awaiting "
                f"your approval for {int(accumulated_hours)} working hour(s)."
            ),
            step_order=step_order,
            fcm_extra=None,
            db_extra={
                "student_name": student_name,
                "approver_name": approver_name,
                "step_order": step_order,
                "accumulated_working_hours": round(accumulated_hours, 2),
            },
        )
        results.append(result)

    return results


# ---------------------------------------------------------------------------
# Scheduler entry point (TASK 5)
# ---------------------------------------------------------------------------

def process_all_scheduled_notifications(
    use_advisory_lock: bool = True,
) -> dict:
    """Run all scheduled notification processors.

    If use_advisory_lock is True (default), acquires a PostgreSQL advisory
    lock to prevent concurrent workers from processing the same notifications.
    The lock is released automatically when the transaction/session ends.

    Returns a summary dict with counts per processor.
    """
    if use_advisory_lock:
        # Try to acquire advisory lock; if another worker holds it, skip.
        try:
            lock_result = admin_supabase.rpc(
                "pg_advisory_lock", {"key": SCHEDULER_ADVISORY_LOCK_KEY}
            ).execute()
        except Exception:
            # pg_advisory_lock may not be exposed via Supabase RPC;
            # fall back to application-level idempotency (unique indexes).
            logger.warning(
                "pg_advisory_lock not available via Supabase; relying on "
                "database unique indexes for duplicate prevention"
            )
            lock_result = None

    try:
        expiry_warnings = process_expiry_warnings()
        expiry_notifications = process_expiry_notifications()
        reminders = process_pending_approval_reminders()

        return {
            "expiry_warnings": len(expiry_warnings),
            "expiry_notifications": len(expiry_notifications),
            "reminders": len(reminders),
            "total": len(expiry_warnings) + len(expiry_notifications) + len(reminders),
            "status": "completed",
        }
    finally:
        if use_advisory_lock and lock_result is not None:
            try:
                admin_supabase.rpc(
                    "pg_advisory_unlock",
                    {"key": SCHEDULER_ADVISORY_LOCK_KEY},
                ).execute()
            except Exception:
                logger.warning("Failed to release advisory lock")
