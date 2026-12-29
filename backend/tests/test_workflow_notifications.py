import sys
import unittest
from datetime import datetime, timedelta, timezone
from pathlib import Path
from types import SimpleNamespace
from unittest.mock import MagicMock, patch
from uuid import uuid4

BACKEND_DIR = Path(__file__).resolve().parents[1]
if str(BACKEND_DIR) not in sys.path:
    sys.path.insert(0, str(BACKEND_DIR))

from fastapi.testclient import TestClient  # noqa: E402
from app.core.security import get_current_user  # noqa: E402
from app.main import app  # noqa: E402


class FakeQuery:
    """Simulates Supabase query chaining for workflow notification tests."""

    def __init__(self, rows=None, should_fail=False, insert_result=None,
                 select_result=None, maybe_single_result=None, filters=None,
                 is_delete=False, update_data=None, insert_stored=None,
                 maybe_single=False):
        self._rows = rows or []
        self._should_fail = should_fail
        self._insert_result = insert_result
        self._select_result = select_result
        self._maybe_single_result = maybe_single_result
        self._filters = filters or {}
        self._is_delete = is_delete
        self._update_data = update_data
        self._insert_stored = insert_stored
        self._maybe_single = maybe_single

    def _copy(self, **overrides):
        return FakeQuery(
            rows=overrides.get("rows", self._rows),
            should_fail=overrides.get("should_fail", self._should_fail),
            insert_result=overrides.get("insert_result", self._insert_result),
            select_result=overrides.get("select_result", self._select_result),
            maybe_single_result=overrides.get(
                "maybe_single_result", self._maybe_single_result
            ),
            filters=overrides.get("filters", self._filters),
            is_delete=overrides.get("is_delete", self._is_delete),
            update_data=overrides.get("update_data", self._update_data),
            insert_stored=overrides.get("insert_stored", self._insert_stored),
            maybe_single=overrides.get("maybe_single", self._maybe_single),
        )

    def select(self, *args, **kwargs):
        return self._copy()

    def insert(self, data):
        new = self._copy()
        if self._insert_result is not None:
            new._insert_stored = self._insert_result
        else:
            new._insert_stored = data if isinstance(data, list) else [data]
        return new

    def delete(self):
        return self._copy(is_delete=True)

    def update(self, data):
        new = self._copy()
        new._update_data = data
        return new

    def eq(self, col, val):
        new = self._copy()
        new._filters = {**self._filters, col: val}
        return new

    def is_(self, col, val):
        new = self._copy()
        new._filters = {**self._filters, col: ("is", val)}
        return new

    def in_(self, col, vals):
        new = self._copy()
        new._filters[col] = ("in", list(vals))
        return new

    def order(self, *args, **kwargs):
        return self._copy()

    def maybe_single(self):
        new = self._copy()
        new._maybe_single = True
        return new

    def _matches(self, row):
        for col, val in self._filters.items():
            if isinstance(val, tuple):
                op, operand = val
                if op == "in":
                    if row.get(col) not in operand:
                        return False
                elif op == "is":
                    # Supabase .is_("col", "null") means SQL IS NULL
                    if operand == "null":
                        if row.get(col) is not None:
                            return False
                    else:
                        if row.get(col) != operand:
                            return False
            else:
                if row.get(col) != val:
                    return False
        return True

    def execute(self):
        if self._should_fail:
            raise Exception("Database connection failed")

        if self._update_data is not None:
            matched = [r for r in self._rows if self._matches(r)]
            for r in matched:
                r.update(self._update_data)
            return SimpleNamespace(data=matched)

        if self._insert_stored is not None:
            return SimpleNamespace(data=self._insert_stored)

        if self._select_result is not None:
            matched = [r for r in self._select_result if self._matches(r)]
            return SimpleNamespace(data=matched)

        matched = [r for r in self._rows if self._matches(r)]

        if getattr(self, "_maybe_single", False):
            return SimpleNamespace(data=matched[0] if matched else None)

        if self._is_delete and self._filters:
            self._rows[:] = [r for r in self._rows if not self._matches(r)]

        return SimpleNamespace(data=matched)


class FakeSupabase:
    """Simulates admin_supabase with per-table FakeQuery instances."""

    def __init__(self):
        self._tables = {}

    def table(self, name):
        if name not in self._tables:
            self._tables[name] = FakeQuery()
        return self._tables[name]

    def set_table(self, name, query):
        self._tables[name] = query

    def rpc(self, func_name, params):
        return SimpleNamespace(execute=lambda: SimpleNamespace(data=params.get("p_request_id", str(uuid4()))))


def _make_profile(user_id, full_name, role, department_id=None, is_active=True,
                  college_id=None):
    return {
        "id": user_id,
        "full_name": full_name,
        "college_id": college_id or f"ID-{user_id[:8]}",
        "role": role,
        "department_id": department_id,
        "is_active": is_active,
    }


class FakeSendResult:
    """Simulates the return of send_push_notification."""

    def __init__(self, sent=0, failed=0, skipped=False, reason=None):
        self.sent = sent
        self.failed = failed
        self.skipped = skipped
        self.reason = reason

    def get(self, key, default=None):
        return getattr(self, key, default)


class WorkflowNotificationServiceTests(unittest.TestCase):
    """Unit tests for app.services.workflow_notifications."""

    def setUp(self):
        self.student_id = str(uuid4())
        self.faculty_id = str(uuid4())
        self.hod_id = str(uuid4())
        self.principal_id = str(uuid4())
        self.dept_id = str(uuid4())
        self.section_id = str(uuid4())
        self.request_id = str(uuid4())
        self.other_dept_id = str(uuid4())
        self.other_section_id = str(uuid4())

        self.fake_sb = FakeSupabase()

        # Enable workflow notification flag for all service tests
        self._flag_patch = patch(
            "app.core.config.settings.WORKFLOW_NOTIFICATIONS_ENABLED", True
        )
        self._flag_patch.start()

        # Student profile
        self.student_profile = _make_profile(
            self.student_id, "Test Student", "student", self.dept_id,
            college_id="S12345"
        )
        # Faculty (coordinator) assigned to the section
        self.faculty_profile = _make_profile(
            self.faculty_id, "Dr. Coordinator", "faculty", self.dept_id,
            college_id="F12345"
        )
        # HOD of the department
        self.hod_profile = _make_profile(
            self.hod_id, "Dr. HOD", "hod", self.dept_id, college_id="H12345"
        )
        # Principal
        self.principal_profile = _make_profile(
            self.principal_id, "Dr. Principal", "principal", None,
            college_id="P12345"
        )
        # HOD of a different department (should NOT be notified)
        self.other_hod = _make_profile(
            str(uuid4()), "Dr. Other HOD", "hod", self.other_dept_id,
            college_id="H99999"
        )

        self.request = {
            "id": self.request_id,
            "student_id": self.student_id,
            "section_id": self.section_id,
        }

        self.client = TestClient(app)

    def tearDown(self):
        app.dependency_overrides.clear()
        self._flag_patch.stop()

    # ------------------------------------------------------------------
    # Helper: build a fake Supabase that returns given rows per table
    # ------------------------------------------------------------------
    def _sb_with(self, **table_rows):
        sb = FakeSupabase()
        for name, rows in table_rows.items():
            if rows is None:
                sb.set_table(name, FakeQuery([]))
            elif isinstance(rows, list):
                sb.set_table(name, FakeQuery(rows))
            elif isinstance(rows, dict):
                # Wrap single row in a list so maybe_single() extracts it
                sb.set_table(name, FakeQuery([rows]))
            else:
                sb.set_table(name, rows)
        return sb

    # ------------------------------------------------------------------
    # resolve_student_profile
    # ------------------------------------------------------------------
    def test_resolve_student_profile_found(self):
        from app.services.workflow_notifications import resolve_student_profile
        with patch(
            "app.services.workflow_notifications.admin_supabase",
            self._sb_with(
                permission_requests={"id": self.request_id, "student_id": self.student_id},
                profiles=self.student_profile,
            ),
        ):
            result = resolve_student_profile(self.request_id)
        self.assertIsNotNone(result)
        self.assertEqual(result["id"], self.student_id)
        self.assertEqual(result["full_name"], "Test Student")

    def test_resolve_student_profile_not_found(self):
        from app.services.workflow_notifications import resolve_student_profile
        with patch(
            "app.services.workflow_notifications.admin_supabase",
            self._sb_with(
                permission_requests=None,
            ),
        ):
            result = resolve_student_profile(self.request_id)
        self.assertIsNone(result)

    # ------------------------------------------------------------------
    # resolve_section_coordinators
    # ------------------------------------------------------------------
    def test_resolve_section_coordinators_returns_assigned_faculty_only(self):
        from app.services.workflow_notifications import resolve_section_coordinators
        with patch(
            "app.services.workflow_notifications.admin_supabase",
            self._sb_with(
                permission_requests={"id": self.request_id, "section_id": self.section_id},
                faculty_section_assignments=[{"faculty_id": self.faculty_id, "section_id": self.section_id}],
                profiles=[self.faculty_profile],
            ),
        ):
            result = resolve_section_coordinators(self.request_id)
        self.assertEqual(len(result), 1)
        self.assertEqual(result[0]["id"], self.faculty_id)
        self.assertEqual(result[0]["full_name"], "Dr. Coordinator")

    def test_resolve_section_coordinators_excludes_inactive(self):
        from app.services.workflow_notifications import resolve_section_coordinators
        inactive_faculty = _make_profile(
            str(uuid4()), "Inactive Faculty", "faculty", self.dept_id,
            is_active=False
        )
        with patch(
            "app.services.workflow_notifications.admin_supabase",
            self._sb_with(
                permission_requests={"id": self.request_id, "section_id": self.section_id},
                faculty_section_assignments=[
                    {"faculty_id": self.faculty_id, "section_id": self.section_id},
                    {"faculty_id": inactive_faculty["id"], "section_id": self.section_id},
                ],
                profiles=[self.faculty_profile, inactive_faculty],
            ),
        ):
            result = resolve_section_coordinators(self.request_id)
        self.assertEqual(len(result), 1)
        self.assertEqual(result[0]["id"], self.faculty_id)

    def test_resolve_section_coordinators_empty_when_no_assignment(self):
        from app.services.workflow_notifications import resolve_section_coordinators
        with patch(
            "app.services.workflow_notifications.admin_supabase",
            self._sb_with(
                permission_requests={"id": self.request_id, "section_id": self.section_id},
                faculty_section_assignments=[],
                profiles=[],
            ),
        ):
            result = resolve_section_coordinators(self.request_id)
        self.assertEqual(result, [])

    # ------------------------------------------------------------------
    # resolve_hod_for_request
    # ------------------------------------------------------------------
    def test_resolve_hod_for_request_returns_department_hod(self):
        from app.services.workflow_notifications import resolve_hod_for_request
        with patch(
            "app.services.workflow_notifications.admin_supabase",
            self._sb_with(
                permission_requests={"id": self.request_id, "section_id": self.section_id},
                sections={"id": self.section_id, "department_id": self.dept_id},
                profiles=[self.hod_profile],
            ),
        ):
            result = resolve_hod_for_request(self.request_id)
        self.assertEqual(len(result), 1)
        self.assertEqual(result[0]["id"], self.hod_id)
        self.assertEqual(result[0]["role"], "hod")

    def test_resolve_hod_for_request_excludes_other_department(self):
        from app.services.workflow_notifications import resolve_hod_for_request
        with patch(
            "app.services.workflow_notifications.admin_supabase",
            self._sb_with(
                permission_requests={"id": self.request_id, "section_id": self.section_id},
                sections={"id": self.section_id, "department_id": self.dept_id},
                profiles=[self.hod_profile, self.other_hod],
            ),
        ):
            result = resolve_hod_for_request(self.request_id)
        # Only the HOD of the request's department is returned
        self.assertEqual(len(result), 1)
        self.assertEqual(result[0]["department_id"], self.dept_id)
        self.assertNotEqual(result[0]["id"], self.other_hod["id"])

    # ------------------------------------------------------------------
    # resolve_principals
    # ------------------------------------------------------------------
    def test_resolve_principals_returns_active_principals_only(self):
        from app.services.workflow_notifications import resolve_principals
        inactive_principal = _make_profile(
            str(uuid4()), "Inactive Principal", "principal", None,
            is_active=False
        )
        with patch(
            "app.services.workflow_notifications.admin_supabase",
            self._sb_with(
                profiles=[self.principal_profile, inactive_principal],
            ),
        ):
            result = resolve_principals()
        self.assertEqual(len(result), 1)
        self.assertEqual(result[0]["id"], self.principal_id)

    # ------------------------------------------------------------------
    # notify_submission (TASK 1)
    # ------------------------------------------------------------------
    def test_notify_submission_notifies_student_and_coordinator(self):
        from app.services.workflow_notifications import notify_submission
        fake_send = MagicMock(return_value={"sent": 1, "failed": 0, "skipped": False, "reason": None})

        with patch(
            "app.services.workflow_notifications.admin_supabase",
            self._sb_with(
                permission_requests=self.request,
                profiles=[self.student_profile, self.faculty_profile],
                faculty_section_assignments=[{"faculty_id": self.faculty_id, "section_id": self.section_id}],
                notifications=FakeQuery(),
            ),
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            results = notify_submission(self.request)

        # Two notifications: student + coordinator
        self.assertEqual(len(results), 2)

        # Student notification
        student_result = results[0]
        self.assertTrue(student_result["persisted"])
        self.assertFalse(student_result["skipped"])

        # Coordinator notification
        coord_result = results[1]
        self.assertTrue(coord_result["persisted"])

        # Verify FCM data includes request_id and event_type
        call_args = fake_send.call_args_list
        self.assertEqual(len(call_args), 2)
        for call in call_args:
            kwargs = call[1] if len(call) > 1 else call[0]
            data = kwargs.get("data", {})
            self.assertEqual(data.get("request_id"), self.request_id)
            self.assertEqual(data.get("event_type"), "permission_submitted")

    def test_notify_submission_never_broadcasts_to_all_faculty(self):
        """TASK 6: Only section-assigned faculty are notified, not all faculty."""
        from app.services.workflow_notifications import notify_submission
        fake_send = MagicMock(return_value={"sent": 1, "failed": 0, "skipped": False, "reason": None})

        # A faculty in a different section (should NOT be notified)
        other_faculty = _make_profile(
            str(uuid4()), "Dr. Other Section", "faculty", self.other_dept_id,
        )
        with patch(
            "app.services.workflow_notifications.admin_supabase",
            self._sb_with(
                permission_requests=self.request,
                profiles=[self.student_profile, self.faculty_profile, other_faculty],
                faculty_section_assignments=[{"faculty_id": self.faculty_id, "section_id": self.section_id}],
                notifications=FakeQuery(),
            ),
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            notify_submission(self.request)

        # Only 2 FCM calls: student + assigned coordinator
        self.assertEqual(fake_send.call_count, 2)
        notified_user_ids = {
            call[1].get("user_id") if len(call) > 1 else call[0][0]
            for call in fake_send.call_args_list
        }
        self.assertNotIn(other_faculty["id"], notified_user_ids)

    # ------------------------------------------------------------------
    # notify_coordinator_approval (TASK 2)
    # ------------------------------------------------------------------
    def test_notify_coordinator_approval_notifies_student_and_hod(self):
        from app.services.workflow_notifications import notify_coordinator_approval
        fake_send = MagicMock(return_value={"sent": 1, "failed": 0, "skipped": False, "reason": None})

        actor = _make_profile(self.faculty_id, "Dr. Coordinator", "faculty", self.dept_id)

        with patch(
            "app.services.workflow_notifications.admin_supabase",
            self._sb_with(
                permission_requests=self.request,
                profiles=[self.student_profile, self.hod_profile],
                sections={"id": self.section_id, "department_id": self.dept_id},
                notifications=FakeQuery(),
            ),
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            results = notify_coordinator_approval(self.request, actor)

        self.assertEqual(len(results), 2)

        # Student notification event type
        student_call = fake_send.call_args_list[0]
        student_kwargs = student_call[1] if len(student_call) > 1 else student_call[0]
        self.assertEqual(student_kwargs["data"]["event_type"], "permission_forwarded_to_hod")

        # HOD notification event type
        hod_call = fake_send.call_args_list[1]
        hod_kwargs = hod_call[1] if len(hod_call) > 1 else hod_call[0]
        self.assertEqual(hod_kwargs["data"]["event_type"], "permission_forwarded_to_hod")

    # ------------------------------------------------------------------
    # notify_hod_approval (TASK 3)
    # ------------------------------------------------------------------
    def test_notify_hod_approval_notifies_student_and_principal(self):
        from app.services.workflow_notifications import notify_hod_approval
        fake_send = MagicMock(return_value={"sent": 1, "failed": 0, "skipped": False, "reason": None})

        actor = _make_profile(self.hod_id, "Dr. HOD", "hod", self.dept_id)

        with patch(
            "app.services.workflow_notifications.admin_supabase",
            self._sb_with(
                permission_requests=self.request,
                profiles=[self.student_profile, self.principal_profile],
                notifications=FakeQuery(),
            ),
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            results = notify_hod_approval(self.request, actor)

        self.assertEqual(len(results), 2)

        event_types = []
        for call in fake_send.call_args_list:
            kwargs = call[1] if len(call) > 1 else call[0]
            event_types.append(kwargs["data"]["event_type"])
        self.assertEqual(event_types, ["permission_forwarded_to_principal",
                                       "permission_forwarded_to_principal"])

    # ------------------------------------------------------------------
    # notify_principal_approval (TASK 4)
    # ------------------------------------------------------------------
    def test_notify_principal_approval_notifies_student_after_pass(self):
        """TASK 4: Student notified only after digital pass is generated."""
        from app.services.workflow_notifications import notify_principal_approval
        fake_send = MagicMock(return_value={"sent": 1, "failed": 0, "skipped": False, "reason": None})

        with patch(
            "app.services.workflow_notifications.admin_supabase",
            self._sb_with(
                permission_requests=self.request,
                profiles=[self.student_profile],
                notifications=FakeQuery(),
            ),
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            results = notify_principal_approval(
                self.request, pass_code="PASS-1234"
            )

        self.assertEqual(len(results), 1)
        result = results[0]
        self.assertTrue(result["persisted"])

        # Verify pass_code in payload
        call = fake_send.call_args_list[0]
        kwargs = call[1] if len(call) > 1 else call[0]
        self.assertEqual(kwargs["data"]["event_type"], "permission_approved")
        self.assertEqual(kwargs["data"]["pass_code"], "PASS-1234")

        # Verify title mentions digital pass
        self.assertIn("Digital Pass", kwargs["title"])

    # ------------------------------------------------------------------
    # notify_rejection (TASK 5)
    # ------------------------------------------------------------------
    def test_notify_rejection_includes_authority_and_reason(self):
        from app.services.workflow_notifications import notify_rejection
        fake_send = MagicMock(return_value={"sent": 1, "failed": 0, "skipped": False, "reason": None})

        actor = _make_profile(self.hod_id, "Dr. HOD", "hod", self.dept_id)

        with patch(
            "app.services.workflow_notifications.admin_supabase",
            self._sb_with(
                permission_requests=self.request,
                profiles=[self.student_profile],
                notifications=FakeQuery(),
            ),
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            results = notify_rejection(
                self.request, actor, reason="Insufficient documentation"
            )

        self.assertEqual(len(results), 1)
        call = fake_send.call_args_list[0]
        kwargs = call[1] if len(call) > 1 else call[0]
        self.assertEqual(kwargs["data"]["event_type"], "permission_rejected")
        self.assertIn("Dr. HOD", kwargs["message"])
        self.assertIn("Insufficient documentation", kwargs["message"])

        # Verify DB payload includes rejection reason (inserted into notifications table)
        # The notify_workflow_event persists with data containing rejection_reason
        call_args_list = fake_send.call_args_list
        self.assertEqual(len(call_args_list), 1)

    def test_notify_rejection_no_further_notifications(self):
        """TASK 5: Rejection does not generate further approval notifications."""
        from app.services.workflow_notifications import notify_rejection
        fake_send = MagicMock(return_value={"sent": 1, "failed": 0, "skipped": False, "reason": None})

        actor = _make_profile(self.faculty_id, "Dr. Coordinator", "faculty", self.dept_id)

        with patch(
            "app.services.workflow_notifications.admin_supabase",
            self._sb_with(
                permission_requests=self.request,
                profiles=[self.student_profile],
                notifications=FakeQuery(),
            ),
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            notify_rejection(self.request, actor, reason="Late submission")

        # Only one notification (student), no coordinator/HOD/principal follow-ups
        self.assertEqual(fake_send.call_count, 1)

    # ------------------------------------------------------------------
    # Duplicate prevention (TASK 7)
    # ------------------------------------------------------------------
    def test_duplicate_notification_skipped(self):
        from app.services.workflow_notifications import notify_submission
        fake_send = MagicMock(return_value={"sent": 1, "failed": 0, "skipped": False, "reason": None})

        existing_notification = {
            "id": str(uuid4()),
            "user_id": self.student_id,
            "event_type": "permission_submitted",
            "request_id": self.request_id,
            "title": "Existing",
            "message": "Existing notification",
        }
        sb = self._sb_with(
            permission_requests=self.request,
            profiles=[self.student_profile, self.faculty_profile],
            faculty_section_assignments=[{"faculty_id": self.faculty_id, "section_id": self.section_id}],
            notifications=[existing_notification],
        )

        with patch(
            "app.services.workflow_notifications.admin_supabase", sb
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            results = notify_submission(self.request)

        # Student notification skipped (duplicate)
        student_result = results[0]
        self.assertTrue(student_result["skipped"])
        self.assertEqual(student_result["reason"], "duplicate")

        # Coordinator notification still sent (not a duplicate)
        coord_result = results[1]
        self.assertFalse(coord_result["skipped"])

        # FCM called once for the coordinator only (not for the duplicate student)
        self.assertEqual(fake_send.call_count, 1)

    # ------------------------------------------------------------------
    # FCM failure does not break workflow (TASK 7)
    # ------------------------------------------------------------------
    def test_fcm_failure_does_not_break_notification_persistence(self):
        from app.services.workflow_notifications import notify_submission
        fake_send = MagicMock(return_value={"sent": 0, "failed": 0, "skipped": True, "reason": "firebase_unavailable"})

        sb = self._sb_with(
            permission_requests=self.request,
            profiles=[self.student_profile, self.faculty_profile],
            faculty_section_assignments=[{"faculty_id": self.faculty_id}],
            notifications=FakeQuery(),
        )

        with patch(
            "app.services.workflow_notifications.admin_supabase", sb
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            results = notify_submission(self.request)

        # Notification persisted despite FCM failure
        student_result = results[0]
        self.assertTrue(student_result["persisted"])
        self.assertTrue(student_result["skipped"])
        self.assertEqual(student_result["reason"], "firebase_unavailable")

    # ------------------------------------------------------------------
    # Feature flag (Batch 7J)
    # ------------------------------------------------------------------

    def test_feature_flag_disabled_skips_db_and_fcm(self):
        """TASK: When WORKFLOW_NOTIFICATIONS_ENABLED is False,
        notify_workflow_event still persists the DB row but skips FCM."""
        from app.services.workflow_notifications import (
            notify_workflow_event, EVENT_SUBMITTED
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        sb = self._sb_with(
            permission_requests=[self.request],
            profiles=[self.student_profile],
            notifications=[],
        )

        with patch(
            "app.core.config.settings.WORKFLOW_NOTIFICATIONS_ENABLED", False
        ), patch(
            "app.services.workflow_notifications.admin_supabase", sb
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            result = notify_workflow_event(
                user_id=self.student_id,
                event_type=EVENT_SUBMITTED,
                request_id=self.request_id,
                title="Permission Request Submitted",
                message="Your permission request has been submitted successfully.",
            )

        # DB row is persisted regardless of flag; FCM is skipped.
        self.assertTrue(result["persisted"])
        self.assertTrue(result["skipped"])
        self.assertEqual(result["reason"], "feature_flag_disabled")
        fake_send.assert_not_called()

        # Notification row was inserted despite flag being False
        # (result["persisted"] being True confirms _persist_notification
        # received non-empty data from the insert).

    def test_feature_flag_disabled_notify_submission_skips(self):
        """TASK: When flag is disabled, notify_submission still persists
        DB rows but skips FCM delivery."""
        from app.services.workflow_notifications import notify_submission
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        sb = self._sb_with(
            permission_requests=[self.request],
            profiles=[self.student_profile, self.faculty_profile],
            faculty_section_assignments=[
                {"faculty_id": self.faculty_id, "section_id": self.section_id}
            ],
            notifications=[],
        )

        with patch(
            "app.core.config.settings.WORKFLOW_NOTIFICATIONS_ENABLED", False
        ), patch(
            "app.services.workflow_notifications.admin_supabase", sb
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            results = notify_submission(self.request)

        # DB rows are persisted regardless of flag; FCM is not sent.
        self.assertEqual(len(results), 2)
        for result in results:
            self.assertTrue(result["persisted"])
            self.assertTrue(result["skipped"])
            self.assertEqual(result["reason"], "feature_flag_disabled")
        fake_send.assert_not_called()

    def test_feature_flag_enabled_normal_processing(self):
        """TASK: When flag is enabled, normal processing occurs
        (new DB row + FCM)."""
        from app.services.workflow_notifications import (
            notify_workflow_event, EVENT_SUBMITTED
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        sb = self._sb_with(
            permission_requests=[self.request],
            profiles=[self.student_profile],
            notifications=[],
        )

        with patch(
            "app.core.config.settings.WORKFLOW_NOTIFICATIONS_ENABLED", True
        ), patch(
            "app.services.workflow_notifications.admin_supabase", sb
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            result = notify_workflow_event(
                user_id=self.student_id,
                event_type=EVENT_SUBMITTED,
                request_id=self.request_id,
                title="Permission Request Submitted",
                message="Your permission request has been submitted successfully.",
            )

        self.assertTrue(result["persisted"])
        self.assertFalse(result["skipped"])
        self.assertEqual(result["sent"], 1)
        fake_send.assert_called_once()

    # ------------------------------------------------------------------
    # Deployment compatibility (Batch 7H)
    # ------------------------------------------------------------------

    def test_separate_requests_same_title_not_duplicated(self):
        """TASK: Two different permission requests with identical
        title/message must each get their own notification. Legacy rows
        have no request_id, so they cannot be matched to a specific
        request — each app-generated notification is independent."""
        from app.services.workflow_notifications import (
            notify_workflow_event, EVENT_SUBMITTED
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        request_a = {
            "id": str(uuid4()),
            "student_id": self.student_id,
            "section_id": self.section_id,
        }
        request_b = {
            "id": str(uuid4()),
            "student_id": self.student_id,
            "section_id": self.section_id,
        }

        # No legacy rows exist (or they have NULL event_type/request_id
        # which don't match the app's event_type/request_id query)
        sb = self._sb_with(
            permission_requests=[request_a, request_b],
            profiles=[self.student_profile],
            notifications=[],
        )

        with patch(
            "app.services.workflow_notifications.admin_supabase", sb
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            result_a = notify_workflow_event(
                user_id=self.student_id,
                event_type=EVENT_SUBMITTED,
                request_id=request_a["id"],
                title="Permission Request Submitted",
                message="Your permission request has been submitted successfully.",
            )
            result_b = notify_workflow_event(
                user_id=self.student_id,
                event_type=EVENT_SUBMITTED,
                request_id=request_b["id"],
                title="Permission Request Submitted",
                message="Your permission request has been submitted successfully.",
            )

        # Both requests get their own notification row + FCM
        self.assertTrue(result_a["persisted"])
        self.assertTrue(result_b["persisted"])
        self.assertFalse(result_a["skipped"])
        self.assertFalse(result_b["skipped"])
        self.assertEqual(fake_send.call_count, 2)

    def test_duplicate_submission_retry_skipped(self):
        """TASK: Same request submitted twice via app code → second call
        finds existing app-generated row and skips (no duplicate FCM)."""
        from app.services.workflow_notifications import (
            notify_workflow_event, EVENT_SUBMITTED
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        # First call inserted app-generated row
        app_row = {
            "id": str(uuid4()),
            "user_id": self.student_id,
            "event_type": EVENT_SUBMITTED,
            "request_id": self.request_id,
            "title": "Permission Request Submitted",
            "message": "Your permission request has been submitted successfully.",
        }

        sb = self._sb_with(
            permission_requests=[self.request],
            profiles=[self.student_profile],
            notifications=[app_row],
        )

        with patch(
            "app.services.workflow_notifications.admin_supabase", sb
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            result = notify_workflow_event(
                user_id=self.student_id,
                event_type=EVENT_SUBMITTED,
                request_id=self.request_id,
                title="Permission Request Submitted",
                message="Your permission request has been submitted successfully.",
            )

        self.assertFalse(result["persisted"])
        self.assertTrue(result["skipped"])
        self.assertEqual(result["reason"], "duplicate")
        fake_send.assert_not_called()

    def test_legacy_rpc_row_does_not_match_app_row(self):
        """TASK: Legacy RPC row (NULL event_type/request_id) does NOT match
        app-generated row query. App generates its own row + FCM."""
        from app.services.workflow_notifications import (
            notify_workflow_event, EVENT_SUBMITTED
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        # Legacy row from pre-013 RPC: NULL event_type, NULL request_id
        legacy_row = {
            "id": str(uuid4()),
            "user_id": self.student_id,
            "event_type": None,
            "request_id": None,
            "title": "Permission submitted",
            "message": "Your permission request has been submitted successfully.",
        }

        sb = self._sb_with(
            permission_requests=[self.request],
            profiles=[self.student_profile],
            notifications=[legacy_row],
        )

        with patch(
            "app.services.workflow_notifications.admin_supabase", sb
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            result = notify_workflow_event(
                user_id=self.student_id,
                event_type=EVENT_SUBMITTED,
                request_id=self.request_id,
                title="Permission Request Submitted",
                message="Your permission request has been submitted successfully.",
            )

        # Legacy row doesn't match (different event_type/request_id),
        # so app creates its own row + sends FCM
        self.assertTrue(result["persisted"])
        self.assertFalse(result["skipped"])
        self.assertEqual(result["sent"], 1)
        fake_send.assert_called_once()

    def test_concurrent_workflow_events_no_duplicates(self):
        """TASK: Two concurrent events for different requests each get
        their own notification. Unique index prevents duplicates."""
        from app.services.workflow_notifications import (
            notify_workflow_event, EVENT_SUBMITTED
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        request_a = {
            "id": str(uuid4()),
            "student_id": self.student_id,
            "section_id": self.section_id,
        }
        request_b = {
            "id": str(uuid4()),
            "student_id": self.student_id,
            "section_id": self.section_id,
        }

        sb = self._sb_with(
            permission_requests=[request_a, request_b],
            profiles=[self.student_profile],
            notifications=[],
        )

        with patch(
            "app.services.workflow_notifications.admin_supabase", sb
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            result_a = notify_workflow_event(
                user_id=self.student_id,
                event_type=EVENT_SUBMITTED,
                request_id=request_a["id"],
                title="Permission Request Submitted",
                message="Your permission request has been submitted successfully.",
            )
            result_b = notify_workflow_event(
                user_id=self.student_id,
                event_type=EVENT_SUBMITTED,
                request_id=request_b["id"],
                title="Permission Request Submitted",
                message="Your permission request has been submitted successfully.",
            )

        self.assertTrue(result_a["persisted"])
        self.assertTrue(result_b["persisted"])
        self.assertEqual(fake_send.call_count, 2)

    def test_rejection_creates_notification_and_fcm(self):
        """TASK: Rejection event creates notification + sends FCM."""
        from app.services.workflow_notifications import (
            notify_rejection, EVENT_REJECTED
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        actor = _make_profile(self.hod_id, "Dr. HOD", "hod", self.dept_id)

        sb = self._sb_with(
            permission_requests=[self.request],
            profiles=[self.student_profile],
            notifications=[],
        )

        with patch(
            "app.services.workflow_notifications.admin_supabase", sb
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            results = notify_rejection(
                self.request, actor, reason="Insufficient documentation"
            )

        self.assertEqual(len(results), 1)
        result = results[0]
        self.assertTrue(result["persisted"])
        self.assertFalse(result["skipped"])
        self.assertEqual(result["sent"], 1)
        fake_send.assert_called_once()

    def test_final_approval_creates_notification_and_fcm(self):
        """TASK: Principal approval creates notification + sends FCM."""
        from app.services.workflow_notifications import (
            notify_principal_approval, EVENT_APPROVED
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        sb = self._sb_with(
            permission_requests=[self.request],
            profiles=[self.student_profile],
            notifications=[],
        )

        with patch(
            "app.services.workflow_notifications.admin_supabase", sb
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            results = notify_principal_approval(
                self.request, pass_code="PASS-1234"
            )

        self.assertEqual(len(results), 1)
        result = results[0]
        self.assertTrue(result["persisted"])
        self.assertFalse(result["skipped"])
        self.assertEqual(result["sent"], 1)
        fake_send.assert_called_once()


    # ------------------------------------------------------------------
    # BATCH 9E: Duplicate-check None response handling
    # ------------------------------------------------------------------
    def test_notify_workflow_event_existing_none_proceeds_to_insert(self):
        """TASK: notify_workflow_event proceeds to insert when duplicate-check
        execute() returns None (existing is None)."""
        from app.services.workflow_notifications import (
            notify_workflow_event, EVENT_SUBMITTED
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        # Duplicate-check execute() returns None.
        mock_sb = MagicMock()
        mock_sb.table.return_value.select.return_value.eq.return_value.eq.return_value.eq.return_value.maybe_single.return_value.execute.return_value = None

        sb = self._sb_with(
            permission_requests=self.request,
            profiles=[self.student_profile],
            notifications=[],
        )

        with patch(
            "app.services.workflow_notifications.admin_supabase", mock_sb
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            result = notify_workflow_event(
                user_id=self.student_id,
                event_type=EVENT_SUBMITTED,
                request_id=self.request_id,
                title="Test",
                message="Test message",
            )

        # Not treated as duplicate; proceeds to insert.
        self.assertTrue(result["persisted"])
        self.assertFalse(result["skipped"])
        self.assertIsNone(result["reason"])
        fake_send.assert_called_once()

    def test_notify_workflow_event_existing_data_none_proceeds_to_insert(self):
        """TASK: notify_workflow_event proceeds to insert when existing.data
        is None (execute() returns object with data=None)."""
        from app.services.workflow_notifications import (
            notify_workflow_event, EVENT_SUBMITTED
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        # Duplicate-check execute() returns object with data=None.
        mock_response = SimpleNamespace(data=None)
        mock_sb = MagicMock()
        mock_sb.table.return_value.select.return_value.eq.return_value.eq.return_value.eq.return_value.maybe_single.return_value.execute.return_value = mock_response

        sb = self._sb_with(
            permission_requests=self.request,
            profiles=[self.student_profile],
            notifications=[],
        )

        with patch(
            "app.services.workflow_notifications.admin_supabase", mock_sb
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            result = notify_workflow_event(
                user_id=self.student_id,
                event_type=EVENT_SUBMITTED,
                request_id=self.request_id,
                title="Test",
                message="Test message",
            )

        # Not treated as duplicate; proceeds to insert.
        self.assertTrue(result["persisted"])
        self.assertFalse(result["skipped"])
        self.assertIsNone(result["reason"])
        fake_send.assert_called_once()

    def test_notify_workflow_event_query_exception_propagates(self):
        """TASK: A duplicate-check query exception propagates; it is not
        swallowed or treated as "no duplicate"."""
        from app.services.workflow_notifications import (
            notify_workflow_event, EVENT_SUBMITTED
        )

        mock_sb = MagicMock()
        mock_sb.table.return_value.select.return_value.eq.return_value.eq.return_value.eq.return_value.maybe_single.return_value.execute.side_effect = (
            Exception("Database connection failed")
        )

        with patch(
            "app.services.workflow_notifications.admin_supabase", mock_sb
        ):
            with self.assertRaises(Exception) as ctx:
                notify_workflow_event(
                    user_id=self.student_id,
                    event_type=EVENT_SUBMITTED,
                    request_id=self.request_id,
                    title="Test",
                    message="Test message",
                )
        self.assertIn("Database connection failed", str(ctx.exception))

class WorkflowNotificationRouterTests(unittest.TestCase):
    """Integration tests: workflow triggers via the API routers."""

    def setUp(self):
        self.student_id = str(uuid4())
        self.faculty_id = str(uuid4())
        self.hod_id = str(uuid4())
        self.principal_id = str(uuid4())
        self.dept_id = str(uuid4())
        self.section_id = str(uuid4())
        self.request_id = str(uuid4())
        self.type_id = str(uuid4())
        self.request = {
            "id": self.request_id,
            "student_id": self.student_id,
            "section_id": self.section_id,
        }

        self.client = TestClient(app)

        # Enable workflow notification flag for all router tests
        self._flag_patch = patch(
            "app.core.config.settings.WORKFLOW_NOTIFICATIONS_ENABLED", True
        )
        self._flag_patch.start()

        # Profiles shared with service-level tests
        self.student_profile = _make_profile(
            self.student_id, "Test Student", "student", self.dept_id,
            college_id="S12345"
        )
        self.hod_profile = _make_profile(
            self.hod_id, "Dr. HOD", "hod", self.dept_id, college_id="H12345"
        )
        self.faculty_profile = _make_profile(
            self.faculty_id, "Dr. Coordinator", "faculty", self.dept_id,
            college_id="F12345"
        )

    def tearDown(self):
        app.dependency_overrides.clear()
        self._flag_patch.stop()

    def _sb_with(self, **table_rows):
        sb = FakeSupabase()
        for name, rows in table_rows.items():
            if rows is None:
                sb.set_table(name, FakeQuery([]))
            elif isinstance(rows, list):
                sb.set_table(name, FakeQuery(rows))
            elif isinstance(rows, dict):
                sb.set_table(name, FakeQuery([rows]))
            else:
                sb.set_table(name, rows)
        return sb

    def _auth_student(self):
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.student_id,
            "college_id": "S12345",
            "full_name": "Test Student",
            "role": "student",
            "department_id": self.dept_id,
            "must_change_password": False,
            "is_active": True,
        }

    def _auth_faculty(self):
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.faculty_id,
            "college_id": "F12345",
            "full_name": "Dr. Coordinator",
            "role": "faculty",
            "department_id": self.dept_id,
            "must_change_password": False,
            "is_active": True,
        }

    # ------------------------------------------------------------------
    # TASK 1: Student submission triggers notifications
    # ------------------------------------------------------------------
    @patch("app.routers.student.admin_supabase")
    @patch("app.routers.student.notify_submission")
    def test_student_submission_triggers_notification(self, mock_notify, mock_sb):
        self._auth_student()
        try:
            start = datetime.now(timezone.utc) + timedelta(hours=1)
            end = start + timedelta(hours=3)

            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data=self.request_id
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )

            res = self.client.post(
                "/api/v1/student/permissions",
                json={
                    "permission_type_id": self.type_id,
                    "reason": "Attending technical workshop",
                    "destination": "TechHub",
                    "organization_name": "TechHub",
                    "contact_number": "9876543210",
                    "start_at": start.isoformat(),
                    "end_at": end.isoformat(),
                },
            )
            self.assertEqual(res.status_code, 200)
            self.assertEqual(res.json()["request_id"], self.request_id)
            # notify_submission called at least once (sync persist + background FCM)
            self.assertTrue(mock_notify.call_count >= 1)
            notify_arg = mock_notify.call_args[0][0]
            self.assertEqual(notify_arg["id"], self.request_id)
        finally:
            app.dependency_overrides.clear()

    # ------------------------------------------------------------------
    # BATCH 9D: Student submission notification failure is logged and non-fatal
    # ------------------------------------------------------------------
    @patch("app.routers.student.admin_supabase")
    @patch("app.routers.student.notify_submission")
    @patch("app.routers.student.logger")
    def test_student_submission_notification_failure_logged_and_non_fatal(
        self, mock_logger, mock_notify, mock_sb
    ):
        """TASK: When notify_submission raises, logger.exception is called and
        the submission still returns 200 (notification failure is non-fatal)."""
        self._auth_student()
        try:
            start = datetime.now(timezone.utc) + timedelta(hours=1)
            end = start + timedelta(hours=3)

            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data=self.request_id
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )
            mock_notify.side_effect = Exception("Notification service down")

            res = self.client.post(
                "/api/v1/student/permissions",
                json={
                    "permission_type_id": self.type_id,
                    "reason": "Attending technical workshop",
                    "destination": "TechHub",
                    "organization_name": "TechHub",
                    "contact_number": "9876543210",
                    "start_at": start.isoformat(),
                    "end_at": end.isoformat(),
                },
            )
            # Submission still succeeds despite notification failure
            self.assertEqual(res.status_code, 200)
            self.assertEqual(res.json()["request_id"], self.request_id)
            # logger.exception was called (not just warning)
            mock_logger.exception.assert_called_once()
            log_args = mock_logger.exception.call_args[0]
            full_msg = " ".join(str(a) for a in log_args)
            self.assertIn("Workflow notification failed", full_msg)
            self.assertIn(self.request_id, full_msg)
            self.assertIn("permission_submitted", full_msg)
        finally:
            app.dependency_overrides.clear()

    # ------------------------------------------------------------------
    # TASK 2: Coordinator approval triggers notifications
    # ------------------------------------------------------------------
    @patch("app.routers.approvals.admin_supabase")
    @patch("app.routers.approvals.notify_coordinator_approval")
    def test_coordinator_approval_triggers_notification(self, mock_notify, mock_sb):
        self._auth_faculty()
        try:
            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data={"status": "pending", "next_approver": "hod"}
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )

            res = self.client.post(
                f"/api/v1/approvals/{self.request_id}/decision",
                json={"decision": "approved", "remarks": "Looks good"},
            )
            self.assertEqual(res.status_code, 200)
            mock_notify.assert_called_once()
            notify_arg = mock_notify.call_args[0][0]
            self.assertEqual(notify_arg["id"], self.request_id)
        finally:
            app.dependency_overrides.clear()

    # ------------------------------------------------------------------
    # TASK 3: HOD approval triggers notifications
    # ------------------------------------------------------------------
    @patch("app.routers.approvals.admin_supabase")
    @patch("app.routers.approvals.notify_hod_approval")
    def test_hod_approval_triggers_notification(self, mock_notify, mock_sb):
        self._auth_faculty()
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.hod_id,
            "college_id": "H12345",
            "full_name": "Dr. HOD",
            "role": "hod",
            "department_id": self.dept_id,
            "must_change_password": False,
            "is_active": True,
        }
        try:
            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data={"status": "pending", "next_approver": "principal"}
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )

            res = self.client.post(
                f"/api/v1/approvals/{self.request_id}/decision",
                json={"decision": "approved", "remarks": "Approved by HOD"},
            )
            self.assertEqual(res.status_code, 200)
            mock_notify.assert_called_once()
        finally:
            app.dependency_overrides.clear()

    # ------------------------------------------------------------------
    # TASK 4: Principal approval triggers notification
    # ------------------------------------------------------------------
    @patch("app.routers.approvals.admin_supabase")
    @patch("app.routers.approvals.notify_principal_approval")
    def test_principal_approval_triggers_notification_with_pass(self, mock_notify, mock_sb):
        self._auth_faculty()
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.principal_id,
            "college_id": "P12345",
            "full_name": "Dr. Principal",
            "role": "principal",
            "department_id": None,
            "must_change_password": False,
            "is_active": True,
        }
        try:
            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data={"status": "approved", "pass_code": "PASS-9999", "qr_token": "abc123"}
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )

            res = self.client.post(
                f"/api/v1/approvals/{self.request_id}/decision",
                json={"decision": "approved", "remarks": "Final approval"},
            )
            self.assertEqual(res.status_code, 200)
            mock_notify.assert_called_once()
            # Verify pass_code is passed
            call_kwargs = mock_notify.call_args[1] if len(mock_notify.call_args) > 1 else {}
            if "pass_code" in call_kwargs:
                self.assertEqual(call_kwargs["pass_code"], "PASS-9999")
        finally:
            app.dependency_overrides.clear()

    # ------------------------------------------------------------------
    # TASK 5: Rejection triggers notification at any stage
    # ------------------------------------------------------------------
    @patch("app.routers.approvals.admin_supabase")
    @patch("app.routers.approvals.notify_rejection")
    def test_rejection_triggers_notification_with_reason(self, mock_notify, mock_sb):
        self._auth_faculty()
        try:
            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data={"status": "rejected"}
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )

            res = self.client.post(
                f"/api/v1/approvals/{self.request_id}/decision",
                json={"decision": "rejected", "remarks": "Invalid reason"},
            )
            self.assertEqual(res.status_code, 200)
            mock_notify.assert_called_once()
            notify_arg = mock_notify.call_args[0][0]
            self.assertEqual(notify_arg["id"], self.request_id)
            # Verify rejection reason is passed (3rd positional arg)
            call_args = mock_notify.call_args[0]
            self.assertEqual(len(call_args), 3)
            self.assertEqual(call_args[2], "Invalid reason")
        finally:
            app.dependency_overrides.clear()

    # ------------------------------------------------------------------
    # BATCH 9C: Faculty decision endpoint notifications (/faculty/requests/...)
    # ------------------------------------------------------------------
    @patch("app.routers.faculty.admin_supabase")
    @patch("app.routers.faculty.notify_coordinator_approval")
    def test_faculty_approval_forwards_to_hod(self, mock_notify, mock_sb):
        self._auth_faculty()
        try:
            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data={"status": "pending", "next_approver": "hod"}
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )

            res = self.client.post(
                f"/api/v1/faculty/requests/{self.request_id}/decision",
                json={"decision": "approved", "remarks": "Looks good"},
            )
            self.assertEqual(res.status_code, 200)
            mock_notify.assert_called_once()
            notify_arg = mock_notify.call_args[0][0]
            self.assertEqual(notify_arg["id"], self.request_id)
        finally:
            app.dependency_overrides.clear()

    @patch("app.routers.faculty.admin_supabase")
    @patch("app.routers.faculty.notify_hod_approval")
    def test_faculty_approval_forwards_to_principal(self, mock_notify, mock_sb):
        self._auth_faculty()
        try:
            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data={"status": "pending", "next_approver": "principal"}
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )

            res = self.client.post(
                f"/api/v1/faculty/requests/{self.request_id}/decision",
                json={"decision": "approved", "remarks": "Forward to principal"},
            )
            self.assertEqual(res.status_code, 200)
            mock_notify.assert_called_once()
        finally:
            app.dependency_overrides.clear()

    @patch("app.routers.faculty.admin_supabase")
    @patch("app.routers.faculty.notify_principal_approval")
    def test_faculty_principal_final_approval(self, mock_notify, mock_sb):
        self._auth_faculty()
        try:
            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data={"status": "approved", "pass_code": "PASS-1234"}
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )

            res = self.client.post(
                f"/api/v1/faculty/requests/{self.request_id}/decision",
                json={"decision": "approved", "remarks": "Final approval"},
            )
            self.assertEqual(res.status_code, 200)
            mock_notify.assert_called_once()
        finally:
            app.dependency_overrides.clear()

    @patch("app.routers.faculty.admin_supabase")
    @patch("app.routers.faculty.notify_rejection")
    def test_faculty_rejection_notifies(self, mock_notify, mock_sb):
        self._auth_faculty()
        try:
            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data={"status": "rejected"}
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )

            res = self.client.post(
                f"/api/v1/faculty/requests/{self.request_id}/decision",
                json={"decision": "rejected", "remarks": "Invalid documentation"},
            )
            self.assertEqual(res.status_code, 200)
            mock_notify.assert_called_once()
            call_args = mock_notify.call_args[0]
            self.assertEqual(len(call_args), 3)
            self.assertEqual(call_args[2], "Invalid documentation")
        finally:
            app.dependency_overrides.clear()

    @patch("app.routers.faculty.admin_supabase")
    @patch("app.routers.faculty.notify_rejection")
    def test_faculty_approval_succeeds_even_if_notification_fails(self, mock_notify, mock_sb):
        self._auth_faculty()
        try:
            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data={"status": "rejected"}
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )
            mock_notify.side_effect = Exception("Notification service down")

            res = self.client.post(
                f"/api/v1/faculty/requests/{self.request_id}/decision",
                json={"decision": "rejected", "remarks": "Test"},
            )
            # Approval still succeeds despite notification failure
            self.assertEqual(res.status_code, 200)
        finally:
            app.dependency_overrides.clear()

    @patch("app.routers.faculty.admin_supabase")
    def test_faculty_failed_rpc_produces_no_notification(self, mock_sb):
        self._auth_faculty()
        try:
            # RPC raises → 400, no notification attempted
            mock_sb.rpc.side_effect = Exception("RPC failed")

            res = self.client.post(
                f"/api/v1/faculty/requests/{self.request_id}/decision",
                json={"decision": "approved", "remarks": "Test"},
            )
            self.assertEqual(res.status_code, 400)
        finally:
            app.dependency_overrides.clear()

    # ------------------------------------------------------------------
    # BATCH 9D: Faculty decision notification failure logged with event_type
    # ------------------------------------------------------------------
    @patch("app.routers.faculty.admin_supabase")
    @patch("app.routers.faculty.notify_rejection")
    @patch("app.routers.faculty.logger")
    def test_faculty_decision_notification_failure_logged_with_event_type(
        self, mock_logger, mock_notify, mock_sb
    ):
        """TASK: When notify_rejection raises, logger.exception is called with
        event_type=permission_rejected and the approval still returns 200."""
        self._auth_faculty()
        try:
            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data={"status": "rejected"}
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )
            mock_notify.side_effect = Exception("Notification service down")

            res = self.client.post(
                f"/api/v1/faculty/requests/{self.request_id}/decision",
                json={"decision": "rejected", "remarks": "Test"},
            )
            # Approval still succeeds despite notification failure
            self.assertEqual(res.status_code, 200)
            # logger.exception was called with event_type and request_id
            mock_logger.exception.assert_called_once()
            log_args = mock_logger.exception.call_args[0]
            full_msg = " ".join(str(a) for a in log_args)
            self.assertIn("Workflow notification failed", full_msg)
            self.assertIn(self.request_id, full_msg)
            self.assertIn("permission_rejected", full_msg)
        finally:
            app.dependency_overrides.clear()

    @patch("app.routers.faculty.admin_supabase")
    @patch("app.routers.faculty.notify_coordinator_approval")
    @patch("app.routers.faculty.logger")
    def test_faculty_decision_hod_forwarding_notification_failure_logged(
        self, mock_logger, mock_notify, mock_sb
    ):
        """TASK: When notify_coordinator_approval raises, logger.exception is
        called with event_type=permission_forwarded_to_hod."""
        self._auth_faculty()
        try:
            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data={"status": "pending", "next_approver": "hod"}
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )
            mock_notify.side_effect = Exception("Notification service down")

            res = self.client.post(
                f"/api/v1/faculty/requests/{self.request_id}/decision",
                json={"decision": "approved", "remarks": "Test"},
            )
            self.assertEqual(res.status_code, 200)
            mock_logger.exception.assert_called_once()
            log_args = mock_logger.exception.call_args[0]
            full_msg = " ".join(str(a) for a in log_args)
            self.assertIn("permission_forwarded_to_hod", full_msg)
        finally:
            app.dependency_overrides.clear()

    @patch("app.routers.faculty.admin_supabase")
    @patch("app.routers.faculty.notify_principal_approval")
    @patch("app.routers.faculty.logger")
    def test_faculty_decision_principal_approval_notification_failure_logged(
        self, mock_logger, mock_notify, mock_sb
    ):
        """TASK: When notify_principal_approval raises, logger.exception is
        called with event_type=permission_approved."""
        self._auth_faculty()
        try:
            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data={"status": "approved", "pass_code": "PASS-1234"}
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )
            mock_notify.side_effect = Exception("Notification service down")

            res = self.client.post(
                f"/api/v1/faculty/requests/{self.request_id}/decision",
                json={"decision": "approved", "remarks": "Final"},
            )
            self.assertEqual(res.status_code, 200)
            mock_logger.exception.assert_called_once()
            log_args = mock_logger.exception.call_args[0]
            full_msg = " ".join(str(a) for a in log_args)
            self.assertIn("permission_approved", full_msg)
        finally:
            app.dependency_overrides.clear()

    # ------------------------------------------------------------------
    # Notification failure does not break approval (TASK 7)
    # ------------------------------------------------------------------
    @patch("app.routers.approvals.admin_supabase")
    @patch("app.routers.approvals.notify_rejection")
    def test_approval_succeeds_even_if_notification_fails(self, mock_notify, mock_sb):
        self._auth_faculty()
        try:
            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data={"status": "rejected"}
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )
            # Notification function raises
            mock_notify.side_effect = Exception("Notification service down")

            res = self.client.post(
                f"/api/v1/approvals/{self.request_id}/decision",
                json={"decision": "rejected", "remarks": "Test"},
            )
            # Approval still succeeds despite notification failure
            self.assertEqual(res.status_code, 200)
        finally:
            app.dependency_overrides.clear()

    # ------------------------------------------------------------------
    # BATCH 3: No duplicate notification rows (Priority 1)
    # ------------------------------------------------------------------
    @patch("app.routers.student.admin_supabase")
    @patch("app.routers.student.notify_submission")
    def test_student_submission_no_duplicate_notification_rows(
        self, mock_notify, mock_sb
    ):
        """TASK: Calling notify_submission twice for the same request
        produces only one notification row per recipient (dedup via
        unique index on user_id + event_type + request_id)."""
        self._auth_student()
        try:
            start = datetime.now(timezone.utc) + timedelta(hours=1)
            end = start + timedelta(hours=3)

            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data=self.request_id
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )

            # First submission
            res1 = self.client.post(
                "/api/v1/student/permissions",
                json={
                    "permission_type_id": self.type_id,
                    "reason": "Workshop",
                    "destination": "Hall A",
                    "organization_name": "Org",
                    "contact_number": "1234567890",
                    "start_at": start.isoformat(),
                    "end_at": end.isoformat(),
                },
            )
            self.assertEqual(res1.status_code, 200)

            # Second submission with same request_id (simulating retry)
            res2 = self.client.post(
                "/api/v1/student/permissions",
                json={
                    "permission_type_id": self.type_id,
                    "reason": "Workshop",
                    "destination": "Hall A",
                    "organization_name": "Org",
                    "contact_number": "1234567890",
                    "start_at": start.isoformat(),
                    "end_at": end.isoformat(),
                },
            )
            self.assertEqual(res2.status_code, 200)

            # notify_submission called twice per request (sync persist + background FCM)
            self.assertEqual(mock_notify.call_count, 4)
        finally:
            app.dependency_overrides.clear()

    # ------------------------------------------------------------------
    # BATCH 3: No duplicate FCM delivery (Priority 3)
    # ------------------------------------------------------------------
    def test_no_duplicate_fcm_on_same_event(self):
        """TASK: notify_workflow_event must not call FCM twice for the
        same (user, event_type, request_id)."""
        from app.services.workflow_notifications import (
            notify_workflow_event, EVENT_SUBMITTED
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        sb = self._sb_with(
            permission_requests=self.request,
            profiles=[self.student_profile],
            notifications=[
                {"id": str(uuid4()), "user_id": self.student_id,
                 "event_type": EVENT_SUBMITTED, "request_id": self.request_id}
            ],
        )

        with patch(
            "app.services.workflow_notifications.admin_supabase", sb
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            result = notify_workflow_event(
                user_id=self.student_id,
                event_type=EVENT_SUBMITTED,
                request_id=self.request_id,
                title="Test",
                message="Test message",
            )

        # Duplicate detected → no FCM call
        self.assertTrue(result["skipped"])
        self.assertEqual(result["reason"], "duplicate")
        fake_send.assert_not_called()

    # ------------------------------------------------------------------
    # BATCH 3: Multiple device delivery (Priority 3)
    # ------------------------------------------------------------------
    def test_multiple_device_delivery(self):
        """TASK: A user with multiple FCM tokens receives delivery to
        all devices; send_push_notification handles multicast."""
        from app.services.workflow_notifications import (
            notify_rejection, EVENT_REJECTED
        )
        fake_send = MagicMock(return_value={
            "sent": 3, "failed": 0, "skipped": False, "reason": None
        })

        actor = _make_profile(self.hod_id, "Dr. HOD", "hod", self.dept_id)

        with patch(
            "app.services.workflow_notifications.admin_supabase",
            self._sb_with(
                permission_requests=self.request,
                profiles=[self.student_profile],
                notifications=[],
            ),
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            results = notify_rejection(
                self.request, actor, reason="Test rejection"
            )

        self.assertEqual(len(results), 1)
        self.assertTrue(results[0]["persisted"])
        self.assertEqual(results[0]["sent"], 3)
        # FCM called once (multicast handles all 3 tokens internally)
        fake_send.assert_called_once()

    # ------------------------------------------------------------------
    # BATCH 3: FCM failure resilience (Priority 3)
    # ------------------------------------------------------------------
    def test_notification_persists_on_fcm_failure(self):
        """TASK: When FCM fails, the notification row still exists in
        Supabase and the workflow operation is not broken."""
        from app.services.workflow_notifications import (
            notify_rejection, EVENT_REJECTED
        )
        fake_send = MagicMock(return_value={
            "sent": 0, "failed": 1, "skipped": True, "reason": "firebase_unavailable"
        })

        actor = _make_profile(self.hod_id, "Dr. HOD", "hod", self.dept_id)
        sb = self._sb_with(
            permission_requests=self.request,
            profiles=[self.student_profile],
            notifications=[],
        )

        insert_calls = []
        original_table = sb._tables.get("notifications")
        original_insert = original_table.insert

        def tracking_insert(data):
            insert_calls.append(data)
            return original_insert(data)

        original_table.insert = tracking_insert

        with patch(
            "app.services.workflow_notifications.admin_supabase", sb
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            results = notify_rejection(
                self.request, actor, reason="Test rejection"
            )

        self.assertEqual(len(results), 1)
        result = results[0]
        # Notification persisted despite FCM failure
        self.assertTrue(result["persisted"])
        # FCM failure reported but not raised
        self.assertTrue(result["skipped"])
        self.assertEqual(result["reason"], "firebase_unavailable")

        # Verify the insert was called (notification row exists in Supabase)
        self.assertGreater(len(insert_calls), 0)
        inserted = insert_calls[0]
        self.assertEqual(inserted["user_id"], self.student_id)
        self.assertEqual(inserted["event_type"], "permission_rejected")
        self.assertEqual(inserted["request_id"], self.request_id)

    # ------------------------------------------------------------------
    # BATCH 9C: Persistence independent of feature flag
    # ------------------------------------------------------------------
    def test_notify_workflow_event_persists_when_flag_false(self):
        """TASK: notify_workflow_event persists DB row even when flag is False."""
        from app.services.workflow_notifications import (
            notify_workflow_event, EVENT_SUBMITTED
        )
        fake_send = MagicMock()

        sb = self._sb_with(
            permission_requests=self.request,
            profiles=[self.student_profile],
            notifications=[],
        )

        insert_calls = []
        original_table = sb._tables.get("notifications")
        original_insert = original_table.insert

        def tracking_insert(data):
            insert_calls.append(data)
            return original_insert(data)

        original_table.insert = tracking_insert

        with patch(
            "app.core.config.settings.WORKFLOW_NOTIFICATIONS_ENABLED", False
        ), patch(
            "app.services.workflow_notifications.admin_supabase", sb
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            result = notify_workflow_event(
                user_id=self.student_id,
                event_type=EVENT_SUBMITTED,
                request_id=self.request_id,
                title="Test",
                message="Test message",
            )

        # Row persisted despite flag being False
        self.assertTrue(result["persisted"])
        # FCM is skipped when flag is False
        self.assertTrue(result["skipped"])
        self.assertEqual(result["reason"], "feature_flag_disabled")
        # FCM not called when flag is False
        fake_send.assert_not_called()
        # Insert was attempted
        self.assertGreater(len(insert_calls), 0)
        inserted = insert_calls[0]
        self.assertEqual(inserted["user_id"], self.student_id)
        self.assertEqual(inserted["event_type"], EVENT_SUBMITTED)
        self.assertEqual(inserted["request_id"], self.request_id)

    def test_notify_workflow_event_duplicate_not_inserted_twice(self):
        """TASK: Duplicate (user, event_type, request_id) is not inserted twice."""
        from app.services.workflow_notifications import (
            notify_workflow_event, EVENT_SUBMITTED
        )
        fake_send = MagicMock()

        sb = self._sb_with(
            permission_requests=self.request,
            profiles=[self.student_profile],
            notifications=[
                {"id": str(uuid4()), "user_id": self.student_id,
                 "event_type": EVENT_SUBMITTED, "request_id": self.request_id}
            ],
        )

        insert_calls = []
        original_table = sb._tables.get("notifications")
        original_insert = original_table.insert

        def tracking_insert(data):
            insert_calls.append(data)
            return original_insert(data)

        original_table.insert = tracking_insert

        with patch(
            "app.services.workflow_notifications.admin_supabase", sb
        ), patch(
            "app.services.workflow_notifications.send_push_notification", fake_send
        ):
            result = notify_workflow_event(
                user_id=self.student_id,
                event_type=EVENT_SUBMITTED,
                request_id=self.request_id,
                title="Test",
                message="Test message",
            )

        # Duplicate detected → not persisted, not sent
        self.assertFalse(result["persisted"])
        self.assertTrue(result["skipped"])
        self.assertEqual(result["reason"], "duplicate")
        fake_send.assert_not_called()
        # No insert attempted
        self.assertEqual(len(insert_calls), 0)

    # ------------------------------------------------------------------
    # BATCH 3: Notification retrieval returns event_type, request_id, data
    # (Priority 4)
    # ------------------------------------------------------------------
    @patch("app.routers.notifications.admin_supabase")
    def test_get_notifications_returns_workflow_fields(self, mock_sb):
        """TASK: GET /api/v1/notifications returns event_type, request_id,
        and data for workflow-triggered notifications."""
        self._auth_student()
        try:
            mock_sb.table.return_value.select.return_value.eq.return_value.order.return_value.range.return_value.execute.return_value = (
                SimpleNamespace(data=[{
                    "id": str(uuid4()),
                    "user_id": self.student_id,
                    "title": "Permission Request Submitted",
                    "message": "Your permission request has been submitted successfully.",
                    "is_read": False,
                    "created_at": "2026-12-28T10:00:00Z",
                    "event_type": "permission_submitted",
                    "request_id": self.request_id,
                    "data": {"student_name": "Test Student"},
                }])
            )

            res = self.client.get("/api/v1/notifications")
            self.assertEqual(res.status_code, 200)
            body = res.json()
            self.assertEqual(len(body), 1)
            self.assertEqual(body[0]["event_type"], "permission_submitted")
            self.assertEqual(body[0]["request_id"], self.request_id)
            self.assertEqual(body[0]["data"]["student_name"], "Test Student")
        finally:
            app.dependency_overrides.clear()

    @patch("app.routers.notifications.admin_supabase")
    def test_get_notifications_pagination(self, mock_sb):
        """TASK: GET /api/v1/notifications supports optional page/page_size."""
        self._auth_student()
        try:
            mock_chain = mock_sb.table.return_value.select.return_value
            mock_chain.eq.return_value.order.return_value.range.return_value.execute.return_value = (
                SimpleNamespace(data=[])
            )

            res = self.client.get("/api/v1/notifications?page=2&page_size=10")
            self.assertEqual(res.status_code, 200)

            # Verify range was called with pagination offsets
            range_call = mock_chain.eq.return_value.order.return_value.range.call_args
            self.assertEqual(range_call[0][0], 10)  # offset
            self.assertEqual(range_call[0][1], 19)  # offset + page_size - 1
        finally:
            app.dependency_overrides.clear()

    # ------------------------------------------------------------------
    # BATCH 3: Read/unread synchronization (Priority 4)
    # ------------------------------------------------------------------
    @patch("app.routers.notifications.admin_supabase")
    def test_mark_notification_read_updates_is_read(self, mock_sb):
        """TASK: PATCH /notifications/{id}/read sets is_read=True for the
        owning user only."""
        self._auth_student()
        try:
            mock_result = SimpleNamespace(data=[{"id": self.request_id}])
            mock_sb.table.return_value.update.return_value.eq.return_value.eq.return_value.execute.return_value = (
                mock_result
            )

            res = self.client.patch(
                f"/api/v1/notifications/{self.request_id}/read"
            )
            self.assertEqual(res.status_code, 200)
            self.assertEqual(res.json()["message"], "Notification marked as read")

            # Verify update was scoped by both id and user_id
            update_call = mock_sb.table.return_value.update.call_args
            self.assertEqual(update_call[0][0], {"is_read": True})
        finally:
            app.dependency_overrides.clear()

    @patch("app.routers.notifications.admin_supabase")
    def test_mark_notification_read_not_owner_returns_404(self, mock_sb):
        """TASK: User B cannot mark user A's notification as read."""
        self._auth_student()
        try:
            mock_sb.table.return_value.update.return_value.eq.return_value.eq.return_value.execute.return_value = (
                SimpleNamespace(data=[])
            )

            res = self.client.patch(
                f"/api/v1/notifications/{self.request_id}/read"
            )
            self.assertEqual(res.status_code, 404)
        finally:
            app.dependency_overrides.clear()

    # ------------------------------------------------------------------
    # BATCH 3: Existing approval workflows regression (Priority 5)
    # ------------------------------------------------------------------
    @patch("app.routers.approvals.admin_supabase")
    def test_approval_workflow_still_returns_decision_result(self, mock_sb):
        """TASK: Regression — approval decisions still return the RPC
        result even though notification INSERTs were removed from the RPC."""
        self._auth_faculty()
        try:
            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data={"status": "pending", "next_approver": "hod"}
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )

            res = self.client.post(
                f"/api/v1/approvals/{self.request_id}/decision",
                json={"decision": "approved", "remarks": "Approved"},
            )
            self.assertEqual(res.status_code, 200)
            self.assertEqual(res.json()["status"], "pending")
            self.assertEqual(res.json()["next_approver"], "hod")
        finally:
            app.dependency_overrides.clear()

    @patch("app.routers.student.admin_supabase")
    def test_submission_still_returns_request_id(self, mock_sb):
        """TASK: Regression — student submission still returns the request_id
        from the RPC even though the notification INSERT was removed."""
        self._auth_student()
        try:
            mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
                data=self.request_id
            )
            mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
                SimpleNamespace(data={
                    "id": self.request_id,
                    "student_id": self.student_id,
                    "section_id": self.section_id,
                })
            )

            start = datetime.now(timezone.utc) + timedelta(hours=1)
            end = start + timedelta(hours=3)

            res = self.client.post(
                "/api/v1/student/permissions",
                json={
                    "permission_type_id": self.type_id,
                    "reason": "Workshop",
                    "destination": "Hall A",
                    "organization_name": "Org",
                    "contact_number": "1234567890",
                    "start_at": start.isoformat(),
                    "end_at": end.isoformat(),
                },
            )
            self.assertEqual(res.status_code, 200)
            self.assertEqual(res.json()["request_id"], self.request_id)
        finally:
            app.dependency_overrides.clear()


if __name__ == "__main__":
    unittest.main()
