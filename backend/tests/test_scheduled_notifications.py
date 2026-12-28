import sys
import unittest
from datetime import datetime, timedelta, timezone, time as dtime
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
from app.core.config import settings  # noqa: E402


class FakeQuery:
    """Simulates Supabase query chaining for scheduled notification tests."""

    def __init__(self, rows=None, should_fail=False, insert_result=None,
                 select_result=None, maybe_single_result=None,
                 update_result=None, delete_result=None,
                 rpc_result=None, filters=None,
                 is_delete=False, update_data=None, insert_stored=None,
                 maybe_single=False):
        self._rows = rows or []
        self._should_fail = should_fail
        self._insert_result = insert_result
        self._select_result = select_result
        self._maybe_single_result = maybe_single_result
        self._update_result = update_result
        self._delete_result = delete_result
        self._rpc_result = rpc_result
        # filters: dict mapping column -> list of (op, operand) tuples
        self._filters = {k: list(v) for k, v in (filters or {}).items()}
        self._is_delete = is_delete
        self._update_data = update_data
        self._insert_stored = insert_stored
        self._maybe_single = maybe_single
        self._order_by = None
        self._range_start = None
        self._range_end = None

    def _copy(self, **overrides):
        return FakeQuery(
            rows=overrides.get("rows", self._rows),
            should_fail=overrides.get("should_fail", self._should_fail),
            insert_result=overrides.get("insert_result", self._insert_result),
            select_result=overrides.get("select_result", self._select_result),
            maybe_single_result=overrides.get(
                "maybe_single_result", self._maybe_single_result
            ),
            update_result=overrides.get("update_result", self._update_result),
            delete_result=overrides.get("delete_result", self._delete_result),
            rpc_result=overrides.get("rpc_result", self._rpc_result),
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
        stored = data if isinstance(data, list) else [data]
        if self._insert_result is not None:
            new._insert_stored = self._insert_result
        else:
            new._insert_stored = stored
        # Persist inserted data to the table's rows for subsequent queries
        self._rows.extend(stored)
        return new

    def update(self, data):
        new = self._copy()
        new._update_data = data
        return new

    def delete(self):
        return self._copy(is_delete=True)

    def eq(self, col, val):
        new = self._copy()
        new._filters.setdefault(col, [])
        new._filters[col].append(("eq", val))
        return new

    def neq(self, col, val):
        new = self._copy()
        new._filters.setdefault(col, [])
        new._filters[col].append(("neq", val))
        return new

    def in_(self, col, vals):
        new = self._copy()
        new._filters.setdefault(col, [])
        new._filters[col].append(("in", list(vals)))
        return new

    def gte(self, col, val):
        new = self._copy()
        new._filters.setdefault(col, [])
        new._filters[col].append(("gte", val))
        return new

    def lte(self, col, val):
        new = self._copy()
        new._filters.setdefault(col, [])
        new._filters[col].append(("lte", val))
        return new

    def order(self, col, desc=False):
        new = self._copy()
        new._order_by = (col, desc)
        return new

    def range(self, start, end):
        new = self._copy()
        new._range_start = start
        new._range_end = end
        return new

    def maybe_single(self):
        new = self._copy()
        new._maybe_single = True
        return new

    def _matches(self, row):
        for col, conditions in self._filters.items():
            for op, operand in conditions:
                if op == "eq":
                    if row.get(col) != operand:
                        return False
                elif op == "in":
                    if row.get(col) not in operand:
                        return False
                elif op == "neq":
                    if row.get(col) == operand:
                        return False
                elif op == "gte":
                    if row.get(col) is None or row.get(col) < operand:
                        return False
                elif op == "lte":
                    if row.get(col) is None or row.get(col) > operand:
                        return False
                elif op == "is":
                    if row.get(col) != operand:
                        return False
        return True

    def execute(self):
        if self._should_fail:
            raise Exception("Database connection failed")

        # UPDATE path
        if self._update_data is not None:
            matched = [r for r in self._rows if self._matches(r)]
            for r in matched:
                r.update(self._update_data)
            return SimpleNamespace(data=matched)

        # INSERT path
        if self._insert_stored is not None:
            return SimpleNamespace(data=self._insert_stored)

        # Override select result
        if self._select_result is not None:
            matched = [r for r in self._select_result if self._matches(r)]
            return SimpleNamespace(data=matched)

        matched = [r for r in self._rows if self._matches(r)]

        # maybe_single: return a single dict or None instead of a list
        if self._maybe_single:
            return SimpleNamespace(data=matched[0] if matched else None)

        # DELETE path
        if self._is_delete and self._filters:
            self._rows[:] = [r for r in self._rows if not self._matches(r)]

        return SimpleNamespace(data=matched)


class FakeSupabase:
    """Simulates admin_supabase with per-table FakeQuery instances."""

    def __init__(self):
        self._tables = {}
        self._rpc_results = {}

    def table(self, name):
        if name not in self._tables:
            self._tables[name] = FakeQuery()
        return self._tables[name]

    def set_table(self, name, query):
        self._tables[name] = query

    def set_rpc_result(self, func_name, result):
        self._rpc_results[func_name] = result

    def rpc(self, func_name, params=None):
        if func_name in self._rpc_results:
            return SimpleNamespace(
                execute=lambda: SimpleNamespace(data=self._rpc_results[func_name])
            )
        # Default: return a simple result
        return SimpleNamespace(
            execute=lambda: SimpleNamespace(data=[{"pg_advisory_lock": 1}])
        )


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


class ScheduledNotificationServiceTests(unittest.TestCase):
    """Unit tests for app.services.scheduled_notifications."""

    def setUp(self):
        self.student_id = str(uuid4())
        self.faculty_id = str(uuid4())
        self.hod_id = str(uuid4())
        self.principal_id = str(uuid4())
        self.dept_id = str(uuid4())
        self.section_id = str(uuid4())
        self.request_id = str(uuid4())
        self.permission_type_id = str(uuid4())

        self.fake_sb = FakeSupabase()

        # Student profile
        self.student_profile = _make_profile(
            self.student_id, "Test Student", "student", self.dept_id,
            college_id="S12345"
        )
        # Faculty assigned to section
        self.faculty_profile = _make_profile(
            self.faculty_id, "Dr. Coordinator", "faculty", self.dept_id,
            college_id="F12345"
        )
        # HOD of department
        self.hod_profile = _make_profile(
            self.hod_id, "Dr. HOD", "hod", self.dept_id, college_id="H12345"
        )
        # Principal
        self.principal_profile = _make_profile(
            self.principal_id, "Dr. Principal", "principal", None,
            college_id="P12345"
        )

        self.request = {
            "id": self.request_id,
            "student_id": self.student_id,
            "section_id": self.section_id,
            "permission_type_id": self.permission_type_id,
            "current_step_order": 1,
            "status": "approved",
            "submitted_at": datetime.now(timezone.utc).isoformat(),
        }

        self.client = TestClient(app)

    def tearDown(self):
        app.dependency_overrides.clear()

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

    # ------------------------------------------------------------------
    # Working hours configuration (TASK 4)
    # ------------------------------------------------------------------
    def test_default_working_hours_when_no_config(self):
        """TASK 4: When no institution working hours config exists,
        safe defaults are used (Mon-Fri 09:00-17:00).
        Python weekday(): 0=Monday, ..., 6=Sunday."""
        from app.services.scheduled_notifications import (
            _get_working_hours_config, _get_holidays
        )
        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(institution_working_hours=[]),
        ):
            config = _get_working_hours_config()
        self.assertEqual(len(config), 5)  # Mon-Fri
        self.assertIn(0, config)  # Monday (Python weekday 0)
        self.assertIn(4, config)  # Friday (Python weekday 4)
        self.assertNotIn(5, config)  # Saturday not a working day
        self.assertNotIn(6, config)  # Sunday not a working day

        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(institution_holidays=[]),
        ):
            holidays = _get_holidays()
        self.assertEqual(holidays, set())

    def test_custom_working_hours_from_config(self):
        """TASK 4: Custom working hours from database config are used.
        SQL day_of_week (1=Monday) converts to Python weekday (0=Monday)."""
        from app.services.scheduled_notifications import _get_working_hours_config
        custom_hours = [
            {
                "day_of_week": 1,  # SQL: Monday
                "start_time": "08:00:00",
                "end_time": "16:00:00",
                "is_working_day": True,
            },
        ]
        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(institution_working_hours=custom_hours),
        ):
            config = _get_working_hours_config()
        # SQL day_of_week 1 (Monday) -> Python weekday 0
        self.assertEqual(len(config), 1)
        self.assertIn(0, config)
        self.assertEqual(config[0][0], dtime(8, 0))
        self.assertEqual(config[0][1], dtime(16, 0))

    def test_holidays_from_config(self):
        """TASK 4: Holidays from database config are used."""
        from app.services.scheduled_notifications import _get_holidays
        holidays_data = [
            {"holiday_date": "2026-12-25", "name": "Christmas"},
        ]
        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(institution_holidays=holidays_data),
        ):
            holidays = _get_holidays()
        self.assertEqual(len(holidays), 1)
        self.assertIn(datetime(2026, 12, 25).date(), holidays)

    def test_working_hours_between_excludes_weekends(self):
        """TASK 4: Working hours calculation excludes weekends."""
        from app.services.scheduled_notifications import _working_hours_between
        # Friday 16:00 to Monday 10:00 with Mon-Fri 9-5
        # Working time: Fri 16:00-17:00 (1h) + Mon 9:00-10:00 (1h) = 2h
        start = datetime(2026, 12, 25, 16, 0, tzinfo=timezone.utc)  # Friday
        end = datetime(2026, 12, 28, 10, 0, tzinfo=timezone.utc)     # Monday
        config = {
            0: (dtime(9, 0), dtime(17, 0)),  # Monday
            1: (dtime(9, 0), dtime(17, 0)),  # Tuesday
            2: (dtime(9, 0), dtime(17, 0)),  # Wednesday
            3: (dtime(9, 0), dtime(17, 0)),  # Thursday
            4: (dtime(9, 0), dtime(17, 0)),  # Friday
        }
        holidays = set()
        hours = _working_hours_between(start, end, config, holidays)
        self.assertAlmostEqual(hours, 2.0, places=1)

    def test_working_hours_between_excludes_holidays(self):
        """TASK 4: Working hours calculation excludes holidays."""
        from app.services.scheduled_notifications import _working_hours_between
        # Friday 16:00 to Monday 10:00, with Friday being a holiday
        # Working time: Mon 9:00-10:00 (1h) only (Friday is holiday)
        start = datetime(2026, 12, 25, 16, 0, tzinfo=timezone.utc)  # Friday
        end = datetime(2026, 12, 28, 10, 0, tzinfo=timezone.utc)     # Monday
        config = {
            0: (dtime(9, 0), dtime(17, 0)),  # Monday
            1: (dtime(9, 0), dtime(17, 0)),  # Tuesday
            2: (dtime(9, 0), dtime(17, 0)),  # Wednesday
            3: (dtime(9, 0), dtime(17, 0)),  # Thursday
            4: (dtime(9, 0), dtime(17, 0)),  # Friday
        }
        holidays = {datetime(2026, 12, 25).date()}  # Friday is holiday
        hours = _working_hours_between(start, end, config, holidays)
        self.assertAlmostEqual(hours, 1.0, places=1)

    # ------------------------------------------------------------------
    # TASK 1: Permission expiry warning
    # ------------------------------------------------------------------
    def test_expiry_warning_15_minutes_before(self):
        """TASK 1: Student notified 15 minutes before expiry."""
        from app.services.scheduled_notifications import (
            process_expiry_warnings, EVENT_EXPIRY_WARNING
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        now = datetime.now(timezone.utc)
        end_at = now + timedelta(minutes=15)

        req = dict(self.request)
        req["end_at"] = end_at.isoformat()
        req["status"] = "approved"

        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                profiles=[self.student_profile],
                notifications=[],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            results = process_expiry_warnings()

        self.assertEqual(len(results), 1)
        self.assertTrue(results[0]["persisted"])
        self.assertFalse(results[0]["skipped"])

        # Verify FCM payload includes request_id and event_type
        call_args = fake_send.call_args
        kwargs = call_args[1] if len(call_args) > 1 else call_args[0]
        data = kwargs.get("data", {})
        self.assertEqual(data.get("event_type"), EVENT_EXPIRY_WARNING)
        self.assertEqual(data.get("request_id"), self.request_id)
        self.assertIn("student_name", data)

    def test_expiry_warning_only_for_approved(self):
        """TASK 1: Only approved permissions get expiry warnings."""
        from app.services.scheduled_notifications import process_expiry_warnings
        fake_send = MagicMock()

        now = datetime.now(timezone.utc)
        end_at = now + timedelta(minutes=15)

        for status in ["rejected", "cancelled", "expired", "pending"]:
            req = dict(self.request)
            req["end_at"] = end_at.isoformat()
            req["status"] = status

            with patch(
                "app.services.scheduled_notifications.admin_supabase",
                self._sb_with(
                    permission_requests=[req],
                    profiles=[self.student_profile],
                    notifications=[],
                ),
            ), patch(
                "app.services.scheduled_notifications.send_push_notification", fake_send
            ):
                results = process_expiry_warnings()

        fake_send.assert_not_called()

    def test_expiry_warning_not_for_already_expired(self):
        """TASK 1: Already expired permissions don't get warnings."""
        from app.services.scheduled_notifications import process_expiry_warnings
        fake_send = MagicMock()

        now = datetime.now(timezone.utc)
        end_at = now - timedelta(minutes=5)  # Already expired

        req = dict(self.request)
        req["end_at"] = end_at.isoformat()
        req["status"] = "approved"

        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                profiles=[self.student_profile],
                notifications=[],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            results = process_expiry_warnings()

        self.assertEqual(len(results), 0)
        fake_send.assert_not_called()

    def test_expiry_warning_sent_once_per_permission(self):
        """TASK 1: Expiry warning sent only once per permission."""
        from app.services.scheduled_notifications import (
            process_expiry_warnings, EVENT_EXPIRY_WARNING
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        now = datetime.now(timezone.utc)
        end_at = now + timedelta(minutes=10)

        req = dict(self.request)
        req["end_at"] = end_at.isoformat()
        req["status"] = "approved"

        # Pre-existing notification for this request + event_type
        existing_notification = {
            "id": str(uuid4()),
            "user_id": self.student_id,
            "event_type": EVENT_EXPIRY_WARNING,
            "request_id": self.request_id,
        }

        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                profiles=[self.student_profile],
                notifications=[existing_notification],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            results = process_expiry_warnings()

        self.assertEqual(len(results), 0)
        fake_send.assert_not_called()

    def test_expiry_warning_sent_immediately_when_less_than_15_min(self):
        """TASK 1: If approval < 15 min before expiry, warning sent immediately."""
        from app.services.scheduled_notifications import process_expiry_warnings
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        now = datetime.now(timezone.utc)
        end_at = now + timedelta(minutes=5)  # Only 5 minutes until expiry

        req = dict(self.request)
        req["end_at"] = end_at.isoformat()
        req["status"] = "approved"

        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                profiles=[self.student_profile],
                notifications=[],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            results = process_expiry_warnings()

        self.assertEqual(len(results), 1)
        fake_send.assert_called_once()

    # ------------------------------------------------------------------
    # TASK 2: Permission expiry notification
    # ------------------------------------------------------------------
    def test_expiry_notification_at_expiry_time(self):
        """TASK 2: Student notified when approved permission expires."""
        from app.services.scheduled_notifications import (
            process_expiry_notifications, EVENT_EXPIRED
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        now = datetime.now(timezone.utc)
        end_at = now - timedelta(minutes=1)  # Just expired

        req = dict(self.request)
        req["end_at"] = end_at.isoformat()
        req["status"] = "approved"

        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                profiles=[self.student_profile],
                notifications=[],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            results = process_expiry_notifications()

        self.assertEqual(len(results), 1)
        self.assertTrue(results[0]["persisted"])

        call_args = fake_send.call_args
        kwargs = call_args[1] if len(call_args) > 1 else call_args[0]
        data = kwargs.get("data", {})
        self.assertEqual(data.get("event_type"), EVENT_EXPIRED)

    def test_expiry_notification_prevents_duplicates(self):
        """TASK 2: Duplicate expiry notifications prevented."""
        from app.services.scheduled_notifications import (
            process_expiry_notifications, EVENT_EXPIRED
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        now = datetime.now(timezone.utc)
        end_at = now - timedelta(minutes=1)

        req = dict(self.request)
        req["end_at"] = end_at.isoformat()
        req["status"] = "approved"

        existing = {
            "id": str(uuid4()),
            "user_id": self.student_id,
            "event_type": EVENT_EXPIRED,
            "request_id": self.request_id,
        }

        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                profiles=[self.student_profile],
                notifications=[existing],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            results = process_expiry_notifications()

        self.assertEqual(len(results), 0)
        fake_send.assert_not_called()

    def test_expiry_notification_only_for_approved(self):
        """TASK 2: Only approved permissions get expiry notifications."""
        from app.services.scheduled_notifications import process_expiry_notifications
        fake_send = MagicMock()

        now = datetime.now(timezone.utc)
        end_at = now - timedelta(minutes=1)

        for status in ["rejected", "cancelled", "pending"]:
            req = dict(self.request)
            req["end_at"] = end_at.isoformat()
            req["status"] = status

            with patch(
                "app.services.scheduled_notifications.admin_supabase",
                self._sb_with(
                    permission_requests=[req],
                    profiles=[self.student_profile],
                    notifications=[],
                ),
            ), patch(
                "app.services.scheduled_notifications.send_push_notification", fake_send
            ):
                results = process_expiry_notifications()

        fake_send.assert_not_called()

    # ------------------------------------------------------------------
    # TASK 3: Pending approval reminders (2 working hours)
    # ------------------------------------------------------------------
    def test_pending_approval_reminder_after_2_working_hours(self):
        """TASK 3: Reminder sent after 2 accumulated working hours."""
        from app.services.scheduled_notifications import (
            process_pending_approval_reminders, EVENT_REMINDER
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        # step_start is 7 days ago; working hours between then and now
        # will always exceed 2 hours regardless of when the test runs
        # (even across weekends).
        step_start = datetime.now(timezone.utc) - timedelta(days=7)

        req = dict(self.request)
        req["status"] = "pending"
        req["current_step_order"] = 1
        req["submitted_at"] = step_start.isoformat()

        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                permission_workflow_steps=[
                    {"permission_type_id": self.permission_type_id,
                     "step_order": 1, "approver_role": "faculty"}
                ],
                faculty_section_assignments=[
                    {"faculty_id": self.faculty_id, "section_id": self.section_id}
                ],
                profiles=[self.faculty_profile],
                notifications=[],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            results = process_pending_approval_reminders()

        self.assertEqual(len(results), 1)
        self.assertTrue(results[0]["persisted"])

        call_args = fake_send.call_args
        kwargs = call_args[1] if len(call_args) > 1 else call_args[0]
        self.assertEqual(kwargs.get("user_id"), self.faculty_id)
        data = kwargs.get("data", {})
        self.assertEqual(data.get("event_type"), EVENT_REMINDER)
        self.assertEqual(data.get("step_order"), 1)

    def test_reminder_not_sent_before_2_working_hours(self):
        """TASK 3: No reminder before 2 accumulated working hours."""
        from app.services.scheduled_notifications import process_pending_approval_reminders
        fake_send = MagicMock()

        step_start = datetime.now(timezone.utc) - timedelta(hours=1)  # Only 1 hour

        req = dict(self.request)
        req["status"] = "pending"
        req["current_step_order"] = 1
        req["submitted_at"] = step_start.isoformat()

        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                permission_workflow_steps=[
                    {"permission_type_id": self.permission_type_id,
                     "step_order": 1, "approver_role": "faculty"}
                ],
                faculty_section_assignments=[
                    {"faculty_id": self.faculty_id, "section_id": self.section_id}
                ],
                profiles=[self.faculty_profile],
                notifications=[],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            results = process_pending_approval_reminders()

        self.assertEqual(len(results), 0)
        fake_send.assert_not_called()

    def test_reminder_only_for_current_approver(self):
        """TASK 3: Only the current responsible approver is notified."""
        from app.services.scheduled_notifications import process_pending_approval_reminders
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        step_start = datetime.now(timezone.utc) - timedelta(days=7)

        req = dict(self.request)
        req["status"] = "pending"
        req["current_step_order"] = 2  # HOD step
        req["submitted_at"] = step_start.isoformat()

        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                permission_workflow_steps=[
                    {"permission_type_id": self.permission_type_id,
                     "step_order": 2, "approver_role": "hod"}
                ],
                sections={"id": self.section_id, "department_id": self.dept_id},
                profiles=[self.hod_profile],
                notifications=[],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            results = process_pending_approval_reminders()

        self.assertEqual(len(results), 1)
        call_args = fake_send.call_args
        kwargs = call_args[1] if len(call_args) > 1 else call_args[0]
        self.assertEqual(kwargs.get("user_id"), self.hod_id)
        self.assertNotEqual(kwargs.get("user_id"), self.faculty_id)

    def test_reminder_suppressed_if_approved_before_reminder(self):
        """TASK 3: Reminder suppressed if request approved before reminder."""
        from app.services.scheduled_notifications import process_pending_approval_reminders
        fake_send = MagicMock()

        step_start = datetime.now(timezone.utc) - timedelta(hours=3)

        req = dict(self.request)
        req["status"] = "approved"  # Already approved
        req["current_step_order"] = 1
        req["submitted_at"] = step_start.isoformat()

        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                profiles=[self.faculty_profile],
                notifications=[],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            results = process_pending_approval_reminders()

        self.assertEqual(len(results), 0)
        fake_send.assert_not_called()

    def test_reminder_suppressed_if_rejected_before_reminder(self):
        """TASK 3: Reminder suppressed if request rejected before reminder."""
        from app.services.scheduled_notifications import process_pending_approval_reminders
        fake_send = MagicMock()

        step_start = datetime.now(timezone.utc) - timedelta(hours=3)

        req = dict(self.request)
        req["status"] = "rejected"  # Already rejected
        req["current_step_order"] = 1
        req["submitted_at"] = step_start.isoformat()

        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                profiles=[self.faculty_profile],
                notifications=[],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            results = process_pending_approval_reminders()

        self.assertEqual(len(results), 0)
        fake_send.assert_not_called()

    def test_reminder_at_most_one_per_stage(self):
        """TASK 3: At most one reminder per approval stage."""
        from app.services.scheduled_notifications import (
            process_pending_approval_reminders, EVENT_REMINDER
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        step_start = datetime.now(timezone.utc) - timedelta(hours=3)

        req = dict(self.request)
        req["status"] = "pending"
        req["current_step_order"] = 1
        req["submitted_at"] = step_start.isoformat()

        # Pre-existing reminder for this request + stage
        existing = {
            "id": str(uuid4()),
            "user_id": self.faculty_id,
            "event_type": EVENT_REMINDER,
            "request_id": self.request_id,
            "step_order": 1,
        }

        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                permission_workflow_steps=[
                    {"permission_type_id": self.permission_type_id,
                     "step_order": 1, "approver_role": "faculty"}
                ],
                faculty_section_assignments=[
                    {"faculty_id": self.faculty_id, "section_id": self.section_id}
                ],
                profiles=[self.faculty_profile],
                notifications=[existing],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            results = process_pending_approval_reminders()

        self.assertEqual(len(results), 0)
        fake_send.assert_not_called()

    def test_reminder_not_sent_to_class_mentors(self):
        """TASK 3: Class mentors are never notified."""
        from app.services.scheduled_notifications import process_pending_approval_reminders
        fake_send = MagicMock()

        step_start = datetime.now(timezone.utc) - timedelta(hours=3)

        req = dict(self.request)
        req["status"] = "pending"
        req["current_step_order"] = 1
        req["submitted_at"] = step_start.isoformat()

        # No faculty assigned to section (only a class mentor, not an approver)
        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                permission_workflow_steps=[
                    {"permission_type_id": self.permission_type_id,
                     "step_order": 1, "approver_role": "faculty"}
                ],
                faculty_section_assignments=[],  # No assigned faculty
                profiles=[],  # No faculty profiles
                notifications=[],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            results = process_pending_approval_reminders()

        self.assertEqual(len(results), 0)
        fake_send.assert_not_called()

    def test_reminder_stage_change_before_reminder(self):
        """TASK 3: Stage changes suppress reminders for the old stage."""
        from app.services.scheduled_notifications import process_pending_approval_reminders
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        step_start = datetime.now(timezone.utc) - timedelta(days=7)

        req = dict(self.request)
        req["status"] = "pending"
        req["current_step_order"] = 2  # Already moved to HOD step
        req["submitted_at"] = step_start.isoformat()

        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                permission_workflow_steps=[
                    {"permission_type_id": self.permission_type_id,
                     "step_order": 2, "approver_role": "hod"}
                ],
                sections={"id": self.section_id, "department_id": self.dept_id},
                profiles=[self.hod_profile],
                notifications=[],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            results = process_pending_approval_reminders()

        # Only HOD notified (current stage), not faculty (old stage)
        self.assertEqual(len(results), 1)
        call_args = fake_send.call_args
        kwargs = call_args[1] if len(call_args) > 1 else call_args[0]
        self.assertEqual(kwargs.get("user_id"), self.hod_id)

    # ------------------------------------------------------------------
    # TASK 5: Duplicate scheduler execution
    # ------------------------------------------------------------------
    def test_duplicate_scheduler_execution_no_duplicate_pushes(self):
        """TASK 5: Running scheduler twice doesn't produce duplicate pushes."""
        from app.services.scheduled_notifications import (
            process_all_scheduled_notifications, EVENT_EXPIRY_WARNING
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        now = datetime.now(timezone.utc)
        end_at = now + timedelta(minutes=10)

        req = dict(self.request)
        req["end_at"] = end_at.isoformat()
        req["status"] = "approved"

        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                profiles=[self.student_profile],
                notifications=[],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            # First run
            result1 = process_all_scheduled_notifications(use_advisory_lock=False)
            self.assertEqual(result1["expiry_warnings"], 1)

            # Second run - should be skipped due to existing notification
            result2 = process_all_scheduled_notifications(use_advisory_lock=False)
            self.assertEqual(result2["expiry_warnings"], 0)

    # ------------------------------------------------------------------
    # TASK 5: Worker restart and missed-job recovery
    # ------------------------------------------------------------------
    def test_missed_job_recovery_after_restart(self):
        """TASK 5: Pending notifications are recovered after restart."""
        from app.services.scheduled_notifications import (
            process_expiry_warnings, EVENT_EXPIRY_WARNING
        )
        fake_send = MagicMock(return_value={
            "sent": 1, "failed": 0, "skipped": False, "reason": None
        })

        now = datetime.now(timezone.utc)
        end_at = now + timedelta(minutes=5)  # Past due (should have been sent earlier)

        req = dict(self.request)
        req["end_at"] = end_at.isoformat()
        req["status"] = "approved"

        # No existing notification (missed job)
        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                profiles=[self.student_profile],
                notifications=[],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            results = process_expiry_warnings()

        # Missed job is picked up
        self.assertEqual(len(results), 1)
        self.assertTrue(results[0]["persisted"])

    # ------------------------------------------------------------------
    # TASK 5: FCM failure resilience
    # ------------------------------------------------------------------
    def test_fcm_failure_does_not_break_scheduler(self):
        """TASK 5: FCM failures are non-fatal; notification still persisted."""
        from app.services.scheduled_notifications import (
            process_expiry_warnings
        )
        fake_send = MagicMock(return_value={
            "sent": 0, "failed": 1, "skipped": True, "reason": "firebase_unavailable"
        })

        now = datetime.now(timezone.utc)
        end_at = now + timedelta(minutes=10)

        req = dict(self.request)
        req["end_at"] = end_at.isoformat()
        req["status"] = "approved"

        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                profiles=[self.student_profile],
                notifications=[],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            results = process_expiry_warnings()

        self.assertEqual(len(results), 1)
        self.assertTrue(results[0]["persisted"])
        self.assertTrue(results[0]["skipped"])
        self.assertEqual(results[0]["reason"], "firebase_unavailable")

    # ------------------------------------------------------------------
    # Working day boundaries
    # ------------------------------------------------------------------
    def test_reminder_respects_working_day_boundaries(self):
        """TASK 4/3: Working hours don't accumulate outside working days."""
        from app.services.scheduled_notifications import (
            process_pending_approval_reminders, _working_hours_between
        )
        fake_send = MagicMock()

        # Friday 16:00 to Monday 9:00 = only 1 hour (Fri 16-17)
        # Less than 2 hours, so no reminder
        step_start = datetime(2026, 12, 25, 16, 0, tzinfo=timezone.utc)  # Friday
        now = datetime(2026, 12, 28, 9, 0, tzinfo=timezone.utc)          # Monday

        config = {
            0: (dtime(9, 0), dtime(17, 0)),  # Monday
            1: (dtime(9, 0), dtime(17, 0)),  # Tuesday
            2: (dtime(9, 0), dtime(17, 0)),  # Wednesday
            3: (dtime(9, 0), dtime(17, 0)),  # Thursday
            4: (dtime(9, 0), dtime(17, 0)),  # Friday
        }
        holidays = set()
        hours = _working_hours_between(step_start, now, config, holidays)
        self.assertAlmostEqual(hours, 1.0, places=1)

        req = dict(self.request)
        req["status"] = "pending"
        req["current_step_order"] = 1
        req["submitted_at"] = step_start.isoformat()

        with patch(
            "app.services.scheduled_notifications.admin_supabase",
            self._sb_with(
                permission_requests=[req],
                permission_workflow_steps=[
                    {"permission_type_id": self.permission_type_id,
                     "step_order": 1, "approver_role": "faculty"}
                ],
                faculty_section_assignments=[
                    {"faculty_id": self.faculty_id, "section_id": self.section_id}
                ],
                profiles=[self.faculty_profile],
                notifications=[],
            ),
        ), patch(
            "app.services.scheduled_notifications.send_push_notification", fake_send
        ):
            results = process_pending_approval_reminders()

        self.assertEqual(len(results), 0)
        fake_send.assert_not_called()


class ScheduledNotificationRouterTests(unittest.TestCase):
    """Integration tests: scheduled notifications via the internal API."""

    def setUp(self):
        self.admin_id = str(uuid4())
        self.client = TestClient(app)

    def tearDown(self):
        app.dependency_overrides.clear()

    @patch("app.routers.internal.process_all_scheduled_notifications")
    def test_process_scheduled_notifications_endpoint(self, mock_process):
        """TASK 5: Internal endpoint triggers scheduler processing."""
        mock_process.return_value = {
            "expiry_warnings": 1,
            "expiry_notifications": 0,
            "reminders": 0,
            "total": 1,
            "status": "completed",
        }

        # Override webhook secret for test
        settings.WEBHOOK_SECRET = "test-secret"
        try:
            res = self.client.post(
                "/api/v1/internal/process-scheduled-notifications",
                headers={"X-Webhook-Secret": "test-secret"},
            )
            self.assertEqual(res.status_code, 200)
            mock_process.assert_called_once()
        finally:
            settings.WEBHOOK_SECRET = ""

    @patch("app.routers.internal.process_all_scheduled_notifications")
    def test_process_scheduled_notifications_rejects_invalid_secret(self, mock_process):
        """TASK 5: Internal endpoint requires valid webhook secret."""
        settings.WEBHOOK_SECRET = "test-secret"
        try:
            res = self.client.post(
                "/api/v1/internal/process-scheduled-notifications",
                headers={"X-Webhook-Secret": "wrong-secret"},
            )
            self.assertEqual(res.status_code, 401)
            mock_process.assert_not_called()
        finally:
            settings.WEBHOOK_SECRET = ""

    @patch("app.routers.internal.process_all_scheduled_notifications")
    def test_process_scheduled_notifications_no_secret(self, mock_process):
        """TASK 5: Internal endpoint rejects missing webhook secret."""
        settings.WEBHOOK_SECRET = "test-secret"
        try:
            res = self.client.post(
                "/api/v1/internal/process-scheduled-notifications",
            )
            self.assertEqual(res.status_code, 401)
            mock_process.assert_not_called()
        finally:
            settings.WEBHOOK_SECRET = ""


if __name__ == "__main__":
    unittest.main()
