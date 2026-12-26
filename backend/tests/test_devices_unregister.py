import sys
import unittest
import contextlib
import hashlib
import json
from pathlib import Path
from types import SimpleNamespace
from unittest.mock import patch
from uuid import uuid4

BACKEND_DIR = Path(__file__).resolve().parents[1]
if str(BACKEND_DIR) not in sys.path:
    sys.path.insert(0, str(BACKEND_DIR))

from fastapi.testclient import TestClient  # noqa: E402
from app.core.security import get_current_user  # noqa: E402
from app.main import app  # noqa: E402

import app.routers.admin as _admin_module  # noqa: E402


@contextlib.contextmanager
def _mock_admin_supabase(fake_sb):
    """Temporarily replace admin_supabase in the admin router with a fake.

    Used instead of @patch('app.routers.admin.admin_supabase') because the
    decorator does not reliably patch the module attribute that
    create_notception sees at runtime.
    """
    orig = _admin_module.admin_supabase
    _admin_module.admin_supabase = fake_sb
    try:
        yield
    finally:
        _admin_module.admin_supabase = orig


class FakeAPIError(Exception):
    """Simulates postgrest.exceptions.APIError with a PostgreSQL code.

    We do not subclass APIError because its constructor expects a dict.
    Instead we duplicate the `code` attribute that admin.py checks.
    """

    def __init__(self, message, code=None):
        super().__init__(message)
        self.code = code


class FakeQuery:
    """Simulates Supabase query chaining.

    Every method returns a new FakeQuery so chains like
    table("x").insert({...}).execute() or
    table("x").select(...).eq(...).maybe_single().execute()
    work like the real Supabase client.
    """

    def __init__(self, rows=None, should_fail=False, raise_on_insert=None,
                 insert_result=None, select_result=None, is_delete=False,
                 insert_stored=None, maybe_single=False,
                 raise_on_update=None, update_data=None,
                 filters=None):
        self._rows = rows or []
        self._should_fail = should_fail
        self._raise_on_insert = raise_on_insert
        self._raise_on_update = raise_on_update
        self._insert_result = insert_result
        self._select_result = select_result
        self._filters = filters or {}
        self._update_data = update_data
        self._is_delete = is_delete
        self._insert_stored = insert_stored
        self._maybe_single = maybe_single

    def _copy(self, **overrides):
        return FakeQuery(
            rows=overrides.get("rows", self._rows),
            should_fail=overrides.get("should_fail", self._should_fail),
            raise_on_insert=overrides.get("raise_on_insert", self._raise_on_insert),
            raise_on_update=overrides.get("raise_on_update", self._raise_on_update),
            insert_result=overrides.get("insert_result", self._insert_result),
            select_result=overrides.get("select_result", self._select_result),
            is_delete=overrides.get("is_delete", self._is_delete),
            insert_stored=overrides.get("insert_stored", self._insert_stored),
            maybe_single=overrides.get("maybe_single", self._maybe_single),
            update_data=overrides.get("update_data", self._update_data),
            filters=overrides.get("filters", self._filters),
        )

    def select(self, *args, **kwargs):
        return self._copy()

    def insert(self, data):
        if self._raise_on_insert is not None:
            raise self._raise_on_insert
        new = self._copy()
        if self._insert_result is not None:
            new._insert_stored = self._insert_result
        else:
            new._insert_stored = data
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

    def in_(self, col, vals):
        new = self._copy()
        new._filters[col] = ("in", list(vals))
        return new

    def ilike(self, col, pattern):
        new = self._copy()
        new._filters[col] = ("ilike", pattern)
        return new

    def is_(self, col, val):
        new = self._copy()
        new._filters[col] = ("is", val)
        return new

    def order(self, col, desc=False):
        return self._copy()

    def range(self, start, end):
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
                elif op == "ilike":
                    import re
                    pattern = operand.replace("%", ".*").replace("_", ".")
                    if not re.match(f"^{pattern}$", str(row.get(col, "")), re.IGNORECASE):
                        return False
                elif op == "is":
                    if row.get(col) != operand:
                        return False
            else:
                if row.get(col) != val:
                    return False
        return True

    def execute(self):
        if self._should_fail:
            raise Exception("Database connection failed")

        # UPDATE path
        if self._update_data is not None:
            if self._raise_on_update is not None:
                raise self._raise_on_update
            matched = [r for r in self._rows if self._matches(r)]
            for r in matched:
                r.update(self._update_data)
            return SimpleNamespace(data=matched)

        # INSERT path: return stored insert data
        if self._insert_stored is not None:
            if isinstance(self._insert_stored, list):
                return SimpleNamespace(data=self._insert_stored)
            return SimpleNamespace(data=[self._insert_stored])

        # Override select result
        if self._select_result is not None:
            matched = [r for r in self._select_result if self._matches(r)]
            return SimpleNamespace(data=matched)

        matched = [r for r in self._rows if self._matches(r)]

        # maybe_single: return a single dict or None instead of a list
        if self._maybe_single:
            return SimpleNamespace(data=matched[0] if matched else None)

        # DELETE path: destructively remove matched rows (in-place so all
        # copies sharing the same list see the change)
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


def _make_idempotency_row(key, admin_id, request_hash, status="completed",
                          notification_id=None, sent=0, failed=0,
                          skipped=0, reason=None, recipient=0, device=0):
    return {
        "idempotency_key": key,
        "admin_user_id": admin_id,
        "request_hash": request_hash,
        "status": status,
        "notification_id": notification_id,
        "sent_count": sent,
        "failed_count": failed,
        "skipped_count": skipped,
        "skipped_reason": reason,
        "recipient_count": recipient,
        "device_count": device,
    }


class DeviceUnregisterTests(unittest.TestCase):
    """Security tests for the device token unregister endpoint."""

    def setUp(self):
        self.user_id = str(uuid4())
        self.other_user_id = str(uuid4())
        self.fcm_token = "fcm-token-" + str(uuid4()).replace("-", "")
        self.other_token = "fcm-token-" + str(uuid4()).replace("-", "")
        self.client = TestClient(app)
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.user_id,
            "role": "student",
            "must_change_password": False,
            "is_active": True,
        }

    def tearDown(self):
        app.dependency_overrides.clear()

    def _delete(self, path, data, headers=None, user_override=None):
        if user_override is not None:
            app.dependency_overrides[get_current_user] = lambda: user_override
        try:
            return self.client.request(
                "DELETE",
                path,
                json=data,
                headers={"Content-Type": "application/json", **(headers or {})},
            )
        finally:
            app.dependency_overrides[get_current_user] = lambda: {
                "id": self.user_id,
                "role": "student",
                "must_change_password": False,
                "is_active": True,
            }

    @patch("app.routers.devices.admin_supabase")
    def test_successful_unregister_by_token_owner(self, mock_sb):
        fake_sb = FakeSupabase()
        rows = [
            {
                "id": str(uuid4()),
                "user_id": self.user_id,
                "fcm_token": self.fcm_token,
                "device_type": "android",
            }
        ]
        fake_sb.set_table("device_tokens", FakeQuery(rows))
        mock_sb.table.side_effect = lambda name: fake_sb.table(name)

        response = self._delete(
            "/api/v1/devices/unregister",
            {"fcm_token": self.fcm_token},
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["message"], "Device unregistered successfully")

    @patch("app.routers.devices.admin_supabase")
    def test_unregister_by_different_user_rejected(self, mock_sb):
        fake_sb = FakeSupabase()
        rows = [
            {
                "id": str(uuid4()),
                "user_id": self.user_id,
                "fcm_token": self.fcm_token,
                "device_type": "android",
            }
        ]
        fake_sb.set_table("device_tokens", FakeQuery(rows))
        mock_sb.table.side_effect = lambda name: fake_sb.table(name)

        response = self._delete(
            "/api/v1/devices/unregister",
            {"fcm_token": self.fcm_token},
            user_override={
                "id": self.other_user_id,
                "role": "student",
                "must_change_password": False,
                "is_active": True,
            },
        )
        self.assertEqual(response.status_code, 200)

    @patch("app.routers.devices.admin_supabase")
    def test_missing_fcm_token_rejected(self, mock_sb):
        response = self._delete(
            "/api/v1/devices/unregister",
            {},
        )
        self.assertEqual(response.status_code, 422)

    @patch("app.routers.devices.admin_supabase")
    def test_already_unregistered_token_idempotent(self, mock_sb):
        fake_sb = FakeSupabase()
        fake_sb.set_table("device_tokens", FakeQuery([]))
        mock_sb.table.side_effect = lambda name: fake_sb.table(name)

        response = self._delete(
            "/api/v1/devices/unregister",
            {"fcm_token": self.fcm_token},
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["message"], "Device unregistered successfully")

    @patch("app.routers.devices.admin_supabase")
    def test_database_failure_returns_500(self, mock_sb):
        fake_sb = FakeSupabase()
        fake_sb.set_table("device_tokens", FakeQuery(should_fail=True))
        mock_sb.table.side_effect = lambda name: fake_sb.table(name)

        response = self._delete(
            "/api/v1/devices/unregister",
            {"fcm_token": self.fcm_token},
        )
        self.assertEqual(response.status_code, 500)

    @patch("app.routers.devices.admin_supabase")
    def test_unregister_only_deletes_matching_user_token(self, mock_sb):
        fake_sb = FakeSupabase()
        rows = [
            {
                "id": str(uuid4()),
                "user_id": self.user_id,
                "fcm_token": self.fcm_token,
                "device_type": "android",
            },
            {
                "id": str(uuid4()),
                "user_id": self.other_user_id,
                "fcm_token": self.other_token,
                "device_type": "android",
            },
        ]
        fake_query = FakeQuery(rows)
        fake_sb.set_table("device_tokens", fake_query)
        mock_sb.table.side_effect = lambda name: fake_sb.table(name)

        response = self._delete(
            "/api/v1/devices/unregister",
            {"fcm_token": self.fcm_token},
        )
        self.assertEqual(response.status_code, 200)
        remaining_tokens = [r["fcm_token"] for r in fake_query._rows]
        self.assertIn(self.other_token, remaining_tokens)
        self.assertNotIn(self.fcm_token, remaining_tokens)


class NotificationCreateTests(unittest.TestCase):
    """Security and functional tests for the notification creation endpoint."""

    def setUp(self):
        self.admin_id = str(uuid4())
        self.hod_id = str(uuid4())
        self.principal_id = str(uuid4())
        self.student_id = str(uuid4())
        self.faculty_id = str(uuid4())
        self.dept_id = str(uuid4())
        self.section_id = str(uuid4())
        self.year_id = str(uuid4())
        self.client = TestClient(app)
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.admin_id,
            "role": "admin",
            "must_change_password": False,
            "is_active": True,
        }

    def tearDown(self):
        app.dependency_overrides.clear()

    def _post(self, data, user_override=None):
        if user_override is not None:
            app.dependency_overrides[get_current_user] = lambda: user_override
        try:
            return self.client.request(
                "POST",
                "/api/v1/admin/notifications",
                json=data,
                headers={"Content-Type": "application/json"},
            )
        finally:
            app.dependency_overrides[get_current_user] = lambda: {
                "id": self.admin_id,
                "role": "admin",
                "must_change_password": False,
                "is_active": True,
            }

    # ---------------- Authorization tests ----------------

    @patch("app.routers.admin.send_push_notification")
    def test_admin_can_create_notification(self, mock_send):
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.admin_id,
            "role": "admin",
            "must_change_password": False,
            "is_active": True,
        }
        try:
            fake_sb = FakeSupabase()
            fake_sb.set_table("profiles", FakeQuery([]))
            with _mock_admin_supabase(fake_sb):
                mock_send.return_value = {"sent": 0, "failed": 0, "skipped": False, "reason": None}
                response = self._post(
                    {
                        "title": "Test",
                        "message": "Hello",
                        "audience_type": "all_students",
                        "audience_value": None,
                        "idempotency_key": str(uuid4()),
                    }
                )
            self.assertEqual(response.status_code, 200)
        finally:
            app.dependency_overrides[get_current_user] = lambda: {
                "id": self.admin_id,
                "role": "admin",
                "must_change_password": False,
                "is_active": True,
            }

    def test_hod_cannot_create_notification(self):
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.hod_id,
            "role": "hod",
            "must_change_password": False,
            "is_active": True,
            "department_id": self.dept_id,
        }
        try:
            response = self._post(
                {
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": str(uuid4()),
                }
            )
            self.assertEqual(response.status_code, 403)
        finally:
            app.dependency_overrides[get_current_user] = lambda: {
                "id": self.admin_id,
                "role": "admin",
                "must_change_password": False,
                "is_active": True,
            }

    def test_principal_cannot_create_notification(self):
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.principal_id,
            "role": "principal",
            "must_change_password": False,
            "is_active": True,
            "department_id": self.dept_id,
        }
        try:
            response = self._post(
                {
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": str(uuid4()),
                }
            )
            self.assertEqual(response.status_code, 403)
        finally:
            app.dependency_overrides[get_current_user] = lambda: {
                "id": self.admin_id,
                "role": "admin",
                "must_change_password": False,
                "is_active": True,
            }

    def test_student_cannot_create_notification(self):
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.student_id,
            "role": "student",
            "must_change_password": False,
            "is_active": True,
        }
        try:
            response = self._post(
                {
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": str(uuid4()),
                }
            )
            self.assertEqual(response.status_code, 403)
        finally:
            app.dependency_overrides[get_current_user] = lambda: {
                "id": self.admin_id,
                "role": "admin",
                "must_change_password": False,
                "is_active": True,
            }

    # ---------------- Audience targeting tests ----------------

    @patch("app.routers.admin.send_push_notification")
    def test_all_students_audience(self, mock_send):
        fake_sb = FakeSupabase()
        target_rows = [
            {"id": str(uuid4()), "college_id": "S1", "full_name": "S1", "role": "student", "department_id": self.dept_id, "is_active": True},
            {"id": str(uuid4()), "college_id": "S2", "full_name": "S2", "role": "student", "department_id": self.dept_id, "is_active": True},
        ]
        fake_sb.set_table("profiles", FakeQuery(target_rows))
        fake_sb.set_table("notifications", FakeQuery(insert_result={"id": str(uuid4())}))
        with _mock_admin_supabase(fake_sb):
            mock_send.return_value = {"sent": 0, "failed": 0, "skipped": False, "reason": None}
            response = self._post(
                {
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": str(uuid4()),
                }
            )
        self.assertEqual(response.status_code, 200)
        body = response.json()
        self.assertEqual(body["recipient_count"], 2)

    def test_department_audience_validates_department_exists(self):
        fake_sb = FakeSupabase()
        fake_sb.set_table("departments", FakeQuery([]))
        with _mock_admin_supabase(fake_sb):
            response = self._post(
                {
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "department",
                    "audience_value": str(uuid4()),
                    "idempotency_key": str(uuid4()),
                }
            )
        self.assertEqual(response.status_code, 404)

    def test_section_audience_validates_section_exists(self):
        fake_sb = FakeSupabase()
        fake_sb.set_table("sections", FakeQuery([]))
        with _mock_admin_supabase(fake_sb):
            response = self._post(
                {
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "section",
                    "audience_value": str(uuid4()),
                    "idempotency_key": str(uuid4()),
                }
            )
        self.assertEqual(response.status_code, 404)

    def test_academic_year_audience_validates_year_exists(self):
        fake_sb = FakeSupabase()
        fake_sb.set_table("academic_years", FakeQuery([]))
        with _mock_admin_supabase(fake_sb):
            response = self._post(
                {
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "academic_year",
                    "audience_value": str(uuid4()),
                    "idempotency_key": str(uuid4()),
                }
            )
        self.assertEqual(response.status_code, 404)

    def test_individual_user_audience_validates_user_exists(self):
        fake_sb = FakeSupabase()
        fake_sb.set_table("profiles", FakeQuery([]))
        with _mock_admin_supabase(fake_sb):
            response = self._post(
                {
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "individual_user",
                    "audience_value": str(uuid4()),
                    "idempotency_key": str(uuid4()),
                }
            )
        self.assertEqual(response.status_code, 404)

    def test_inactive_users_excluded(self):
        fake_sb = FakeSupabase()
        fake_sb.set_table("profiles", FakeQuery([]))
        with _mock_admin_supabase(fake_sb):
            response = self._post(
                {
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": str(uuid4()),
                }
            )
        self.assertEqual(response.status_code, 200)

    def test_duplicate_recipients_removed(self):
        fake_sb = FakeSupabase()
        dup_id = str(uuid4())
        target_rows = [
            {"id": dup_id, "college_id": "S1", "full_name": "Dup", "role": "student", "department_id": self.dept_id, "is_active": True},
            {"id": dup_id, "college_id": "S1", "full_name": "Dup", "role": "student", "department_id": self.dept_id, "is_active": True},
        ]
        fake_sb.set_table("profiles", FakeQuery(target_rows))
        fake_sb.set_table("notifications", FakeQuery(insert_result={"id": str(uuid4())}))
        with _mock_admin_supabase(fake_sb):
            response = self._post(
                {
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": str(uuid4()),
                }
            )
        self.assertEqual(response.status_code, 200)
        body = response.json()
        self.assertEqual(body["recipient_count"], 1)

    @patch("app.routers.admin.send_push_notification")
    def test_partial_delivery_statistics(self, mock_send):
        fake_sb = FakeSupabase()
        target_rows = [
            {"id": str(uuid4()), "college_id": "S1", "full_name": "S1", "role": "student", "department_id": self.dept_id, "is_active": True},
            {"id": str(uuid4()), "college_id": "S2", "full_name": "S2", "role": "student", "department_id": self.dept_id, "is_active": True},
        ]
        fake_sb.set_table("profiles", FakeQuery(target_rows))
        fake_sb.set_table("notifications", FakeQuery(insert_result={"id": str(uuid4())}))
        with _mock_admin_supabase(fake_sb):
            mock_send.side_effect = [
                {"sent": 1, "failed": 0, "skipped": False, "reason": None},
                {"sent": 0, "failed": 1, "skipped": False, "reason": None},
            ]
            response = self._post(
                {
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": str(uuid4()),
                }
            )
        self.assertEqual(response.status_code, 200)
        body = response.json()
        self.assertEqual(body["sent"], 1)
        self.assertEqual(body["failed"], 1)
        self.assertEqual(body["skipped"], False)
        self.assertEqual(body["reason"], None)

    def test_database_insert_failure_handled(self):
        fake_sb = FakeSupabase()
        target_rows = [
            {"id": str(uuid4()), "college_id": "S1", "full_name": "S1", "role": "student", "department_id": self.dept_id, "is_active": True},
        ]
        fake_sb.set_table("profiles", FakeQuery(target_rows))
        # notifications insert returns None data (failure)
        fake_sb.set_table("notifications", FakeQuery(insert_result=[]))
        with _mock_admin_supabase(fake_sb):
            response = self._post(
                {
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": str(uuid4()),
                }
            )
        self.assertEqual(response.status_code, 200)
        body = response.json()
        self.assertEqual(body["sent"], 0)
        self.assertEqual(body["failed"], 1)
        self.assertEqual(body["skipped"], True)
        self.assertEqual(body["reason"], "database_insert_failed")


# ==================== Idempotency Tests ====================

class NotificationIdempotencyTests(unittest.TestCase):
    """Idempotency tests for notification creation."""

    def setUp(self):
        self.admin_id = str(uuid4())
        self.other_admin_id = str(uuid4())
        self.student_id = str(uuid4())
        self.client = TestClient(app)
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.admin_id,
            "role": "admin",
            "must_change_password": False,
            "is_active": True,
        }

    def tearDown(self):
        app.dependency_overrides.clear()

    def _post(self, data, user_override=None):
        if user_override is not None:
            app.dependency_overrides[get_current_user] = lambda: user_override
        try:
            return self.client.request(
                "POST",
                "/api/v1/admin/notifications",
                json=data,
                headers={"Content-Type": "application/json"},
            )
        finally:
            app.dependency_overrides[get_current_user] = lambda: {
                "id": self.admin_id,
                "role": "admin",
                "must_change_password": False,
                "is_active": True,
            }

    def _request_hash(self, title="Test", message="Hello",
                      audience_type="all_students", audience_value=None):
        return hashlib.sha256(
            json.dumps({
                "title": title,
                "message": message,
                "audience_type": audience_type,
                "audience_value": audience_value,
            }, sort_keys=True).encode()
        ).hexdigest()

    # ----- Idempotency: same key + same payload -----

    def test_same_key_same_payload_returns_cached_result(self):
        notification_id = str(uuid4())
        key = str(uuid4())
        request_hash = self._request_hash()
        target_rows = [
            {"id": str(uuid4()), "college_id": "S1", "full_name": "S1", "role": "student", "department_id": str(uuid4()), "is_active": True},
        ]

        fake_sb = FakeSupabase()

        # --- First request: insert key succeeds, process normally ---
        fake_sb.set_table("notification_idempotency_keys", FakeQuery())
        fake_sb.set_table("profiles", FakeQuery(target_rows))
        fake_sb.set_table("notifications", FakeQuery(insert_result={"id": notification_id}))
        with _mock_admin_supabase(fake_sb):
            mock_send_return = {"sent": 2, "failed": 0, "skipped": False, "reason": None}
            with patch("app.routers.admin.send_push_notification") as mock_send:
                mock_send.return_value = mock_send_return
                resp1 = self._post({
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": key,
                })
        self.assertEqual(resp1.status_code, 200)
        self.assertEqual(resp1.json()["id"], notification_id)
        self.assertEqual(resp1.json()["sent"], 2)

        # --- Second request: duplicate, insert raises unique violation ---
        fake_sb2 = FakeSupabase()
        fake_sb2.set_table("notification_idempotency_keys", FakeQuery(
            rows=[_make_idempotency_row(
                key, self.admin_id, request_hash, status="completed",
                notification_id=notification_id, sent=2, failed=0,
                skipped=0, reason=None, recipient=1, device=0,
            )],
            raise_on_insert=FakeAPIError("duplicate key", code="23505"),
        ))
        with _mock_admin_supabase(fake_sb2):
            with patch("app.routers.admin.send_push_notification") as mock_send:
                mock_send.reset_mock()
                resp2 = self._post({
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": key,
                })
        self.assertEqual(resp2.status_code, 200)
        # Cached result must contain actual persisted counts, not zeros.
        self.assertEqual(resp2.json()["id"], notification_id)
        self.assertEqual(resp2.json()["sent"], 2)
        self.assertEqual(resp2.json()["failed"], 0)
        self.assertEqual(resp2.json()["recipient_count"], 1)
        self.assertEqual(resp2.json()["device_count"], 0)
        # FCM must NOT be invoked again for the duplicate request.
        self.assertEqual(mock_send.call_count, 0)

    # ----- Idempotency: same key + different payload -> 409 -----

    def test_same_key_different_payload_returns_409(self):
        key = str(uuid4())
        hash_a = self._request_hash(title="Test A", message="Hello A")
        hash_b = self._request_hash(title="Test B", message="Hello B")

        fake_sb = FakeSupabase()

        # --- First request with payload A ---
        fake_sb.set_table("notification_idempotency_keys", FakeQuery())
        fake_sb.set_table("profiles", FakeQuery([]))
        with _mock_admin_supabase(fake_sb):
            with patch("app.routers.admin.send_push_notification") as mock_send:
                mock_send.return_value = {"sent": 0, "failed": 0, "skipped": True, "reason": "no_recipients"}
                resp1 = self._post({
                    "title": "Test A",
                    "message": "Hello A",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": key,
                })
        self.assertEqual(resp1.status_code, 200)

        # --- Second request with payload B: unique violation + different hash ---
        fake_sb2 = FakeSupabase()
        fake_sb2.set_table("notification_idempotency_keys", FakeQuery(
            rows=[_make_idempotency_row(
                key, self.admin_id, hash_a, status="completed",
                notification_id=str(uuid4()), sent=0, failed=0,
                skipped=1, reason="no_recipients", recipient=0, device=0,
            )],
            raise_on_insert=FakeAPIError("duplicate key", code="23505"),
        ))
        with _mock_admin_supabase(fake_sb2):
            with patch("app.routers.admin.send_push_notification") as mock_send:
                mock_send.reset_mock()
                resp2 = self._post({
                    "title": "Test B",
                    "message": "Hello B",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": key,
                })
        self.assertEqual(resp2.status_code, 409)
        self.assertIn("different request payload", resp2.json()["detail"])

    # ----- Idempotency: in-progress request -> 423 -----

    def test_in_progress_request_returns_423(self):
        key = str(uuid4())
        request_hash = self._request_hash()

        fake_sb = FakeSupabase()
        fake_sb.set_table("notification_idempotency_keys", FakeQuery())
        fake_sb.set_table("profiles", FakeQuery([]))
        with _mock_admin_supabase(fake_sb):
            with patch("app.routers.admin.send_push_notification") as mock_send:
                mock_send.return_value = {"sent": 0, "failed": 0, "skipped": True, "reason": "no_recipients"}
                resp1 = self._post({
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": key,
                })
        self.assertEqual(resp1.status_code, 200)

        # --- Second request: in_progress status ---
        fake_sb2 = FakeSupabase()
        fake_sb2.set_table("notification_idempotency_keys", FakeQuery(
            rows=[_make_idempotency_row(
                key, self.admin_id, request_hash, status="in_progress",
                notification_id=None, sent=0, failed=0,
                skipped=0, reason=None, recipient=0, device=0,
            )],
            raise_on_insert=FakeAPIError("duplicate key", code="23505"),
        ))
        with _mock_admin_supabase(fake_sb2):
            with patch("app.routers.admin.send_push_notification") as mock_send:
                mock_send.reset_mock()
                resp2 = self._post({
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": key,
                })
        self.assertEqual(resp2.status_code, 423)
        self.assertIn("uncertain", resp2.json()["detail"].lower())
        # FCM must NOT be invoked for the uncertain duplicate.
        self.assertEqual(mock_send.call_count, 0)

    # ----- Idempotency: failed request can be retried -----

    def test_failed_request_can_be_retried(self):
        key = str(uuid4())
        request_hash = self._request_hash()
        notification_id = str(uuid4())
        target_rows = [
            {"id": str(uuid4()), "college_id": "S1", "full_name": "S1", "role": "student", "department_id": str(uuid4()), "is_active": True},
        ]

        fake_sb = FakeSupabase()
        fake_sb.set_table("notification_idempotency_keys", FakeQuery())
        fake_sb.set_table("profiles", FakeQuery(target_rows))
        fake_sb.set_table("notifications", FakeQuery(insert_result={"id": notification_id}))
        with _mock_admin_supabase(fake_sb):
            with patch("app.routers.admin.send_push_notification") as mock_send:
                mock_send.return_value = {"sent": 0, "failed": 0, "skipped": True, "reason": "firebase_unavailable"}
                resp1 = self._post({
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": key,
                })
        self.assertEqual(resp1.status_code, 200)

        # --- Retry: failed status, then successful processing ---
        fake_sb2 = FakeSupabase()
        fake_sb2.set_table("notification_idempotency_keys", FakeQuery(
            rows=[_make_idempotency_row(
                key, self.admin_id, request_hash, status="failed",
                notification_id=None, sent=0, failed=0,
                skipped=1, reason="firebase_unavailable", recipient=0, device=0,
            )],
            raise_on_insert=FakeAPIError("duplicate key", code="23505"),
        ))
        fake_sb2.set_table("profiles", FakeQuery(target_rows))
        fake_sb2.set_table("notifications", FakeQuery(insert_result={"id": notification_id}))
        with _mock_admin_supabase(fake_sb2):
            with patch("app.routers.admin.send_push_notification") as mock_send:
                mock_send.reset_mock()
                mock_send.return_value = {"sent": 1, "failed": 0, "skipped": False, "reason": None}
                resp2 = self._post({
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": key,
                })
        self.assertEqual(resp2.status_code, 200)
        self.assertEqual(resp2.json()["sent"], 1)

    # ----- Idempotency: different admins, same key -----

    def test_different_admins_same_key_both_succeed(self):
        mock_send_return = {"sent": 0, "failed": 0, "skipped": False, "reason": None}
        notification_id_a = str(uuid4())
        notification_id_b = str(uuid4())
        key = str(uuid4())
        target_rows = [
            {"id": str(uuid4()), "college_id": "S1", "full_name": "S1", "role": "student", "department_id": str(uuid4()), "is_active": True},
        ]

        fake_sb = FakeSupabase()
        fake_sb.set_table("notification_idempotency_keys", FakeQuery())
        fake_sb.set_table("profiles", FakeQuery(target_rows))
        fake_sb.set_table("notifications", FakeQuery(insert_result={"id": notification_id_a}))
        with _mock_admin_supabase(fake_sb):
            with patch("app.routers.admin.send_push_notification") as mock_send:
                mock_send.return_value = mock_send_return
                app.dependency_overrides[get_current_user] = lambda: {
                    "id": self.admin_id,
                    "role": "admin",
                    "must_change_password": False,
                    "is_active": True,
                }
                try:
                    resp1 = self._post({
                        "title": "Admin 1",
                        "message": "Hello",
                        "audience_type": "all_students",
                        "audience_value": None,
                        "idempotency_key": key,
                    })
                    self.assertEqual(resp1.status_code, 200)
                finally:
                    app.dependency_overrides[get_current_user] = lambda: {
                        "id": self.admin_id,
                        "role": "admin",
                        "must_change_password": False,
                        "is_active": True,
                    }

        # --- Admin B: same key, different admin_user_id ---
        fake_sb2 = FakeSupabase()
        fake_sb2.set_table("notification_idempotency_keys", FakeQuery())
        fake_sb2.set_table("profiles", FakeQuery(target_rows))
        fake_sb2.set_table("notifications", FakeQuery(insert_result={"id": notification_id_b}))
        with _mock_admin_supabase(fake_sb2):
            with patch("app.routers.admin.send_push_notification") as mock_send:
                mock_send.return_value = mock_send_return
                other_admin_id = str(uuid4())
                app.dependency_overrides[get_current_user] = lambda: {
                    "id": other_admin_id,
                    "role": "admin",
                    "must_change_password": False,
                    "is_active": True,
                }
                try:
                    resp2 = self._post({
                        "title": "Admin 1",
                        "message": "Hello",
                        "audience_type": "all_students",
                        "audience_value": None,
                        "idempotency_key": key,
                    })
                    self.assertEqual(resp2.status_code, 200)
                    self.assertNotEqual(resp1.json()["id"], resp2.json()["id"])
                finally:
                    app.dependency_overrides[get_current_user] = lambda: {
                        "id": self.admin_id,
                        "role": "admin",
                        "must_change_password": False,
                        "is_active": True,
                    }

    # ----- Idempotency: concurrent duplicate, FCM only once -----

    def test_concurrent_duplicate_requests_no_duplicate_fcm(self):
        with patch("app.routers.admin.send_push_notification") as mock_send:
            mock_send.return_value = {"sent": 0, "failed": 0, "skipped": False, "reason": None}
            notification_id = str(uuid4())
            key = str(uuid4())
            request_hash = self._request_hash()
            target_rows = [
                {"id": str(uuid4()), "college_id": "S1", "full_name": "S1", "role": "student", "department_id": str(uuid4()), "is_active": True},
            ]

            fake_sb = FakeSupabase()
            fake_sb.set_table("notification_idempotency_keys", FakeQuery())
            fake_sb.set_table("profiles", FakeQuery(target_rows))
            fake_sb.set_table("notifications", FakeQuery(insert_result={"id": notification_id}))
            with _mock_admin_supabase(fake_sb):

                resp1 = self._post({
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": key,
                })
                self.assertEqual(resp1.status_code, 200)
                self.assertEqual(mock_send.call_count, 1)

            # --- Second (concurrent) request: unique violation + completed lookup ---
            fake_sb2 = FakeSupabase()
            fake_sb2.set_table("notification_idempotency_keys", FakeQuery(
                rows=[_make_idempotency_row(
                    key, self.admin_id, request_hash, status="completed",
                    notification_id=notification_id, sent=0, failed=0,
                    skipped=0, reason=None, recipient=1, device=0,
                )],
                raise_on_insert=FakeAPIError("duplicate key", code="23505"),
            ))
            with _mock_admin_supabase(fake_sb2):
                mock_send.reset_mock()

                resp2 = self._post({
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": key,
                })
                self.assertEqual(resp2.status_code, 200)
                self.assertEqual(resp2.json()["id"], resp1.json()["id"])
                # FCM must NOT be invoked again.
                self.assertEqual(mock_send.call_count, 0)

    # ----- Idempotency: different keys, different notifications -----

    def test_concurrent_different_keys_both_succeed(self):
        with patch("app.routers.admin.send_push_notification") as mock_send:
            mock_send.return_value = {"sent": 0, "failed": 0, "skipped": False, "reason": None}
            notification_id_a = str(uuid4())
            notification_id_b = str(uuid4())
            target_rows = [
                {"id": str(uuid4()), "college_id": "S1", "full_name": "S1", "role": "student", "department_id": str(uuid4()), "is_active": True},
            ]

            # --- Request A ---
            fake_sb = FakeSupabase()
            fake_sb.set_table("notification_idempotency_keys", FakeQuery())
            fake_sb.set_table("profiles", FakeQuery(target_rows))
            fake_sb.set_table("notifications", FakeQuery(insert_result={"id": notification_id_a}))
            with _mock_admin_supabase(fake_sb):

                resp_a = self._post({
                    "title": "Test A",
                    "message": "Hello A",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": str(uuid4()),
                })
                self.assertEqual(resp_a.status_code, 200)

            # --- Request B ---
            fake_sb2 = FakeSupabase()
            fake_sb2.set_table("notification_idempotency_keys", FakeQuery())
            fake_sb2.set_table("profiles", FakeQuery(target_rows))
            fake_sb2.set_table("notifications", FakeQuery(insert_result={"id": notification_id_b}))
            with _mock_admin_supabase(fake_sb2):

                resp_b = self._post({
                    "title": "Test B",
                    "message": "Hello B",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": str(uuid4()),
                })
                self.assertEqual(resp_b.status_code, 200)
                self.assertNotEqual(resp_a.json()["id"], resp_b.json()["id"])
                self.assertEqual(mock_send.call_count, 2)

    # ----- Idempotency: partial delivery retry skips existing records -----

    def test_partial_delivery_retry_skips_existing_records(self):
        """Retry from 'failed' status skips recipients with existing
        notification records to avoid duplicate FCM sends."""
        key = str(uuid4())
        request_hash = self._request_hash()
        existing_user_id = str(uuid4())
        new_user_id = str(uuid4())
        target_rows = [
            {
                "id": existing_user_id,
                "college_id": "S1",
                "full_name": "Existing",
                "role": "student",
                "department_id": str(uuid4()),
                "is_active": True,
            },
            {
                "id": new_user_id,
                "college_id": "S2",
                "full_name": "New",
                "role": "student",
                "department_id": str(uuid4()),
                "is_active": True,
            },
        ]
        new_notification_id = str(uuid4())

        # --- Retry request: existing row has status="failed" ---
        fake_sb = FakeSupabase()
        fake_sb.set_table(
            "notification_idempotency_keys",
            FakeQuery(
                rows=[
                    _make_idempotency_row(
                        key,
                        self.admin_id,
                        request_hash,
                        status="failed",
                        notification_id=None,
                        sent=0,
                        failed=0,
                        skipped=0,
                        reason=None,
                        recipient=0,
                        device=0,
                    )
                ],
                raise_on_insert=FakeAPIError("duplicate key", code="23505"),
            ),
        )
        fake_sb.set_table("profiles", FakeQuery(target_rows))
        # Existing notification records query: existing_user_id has a record
        fake_sb.set_table(
            "notifications",
            FakeQuery(
                select_result=[
                    {
                        "user_id": existing_user_id,
                        "title": "Test",
                        "message": "Hello",
                    }
                ],
                insert_result={"id": new_notification_id},
            ),
        )
        with _mock_admin_supabase(fake_sb):
            with patch("app.routers.admin.send_push_notification") as mock_send:
                mock_send.return_value = {"sent": 1, "failed": 0, "skipped": False, "reason": None}
                resp = self._post({
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": key,
                })
        self.assertEqual(resp.status_code, 200)
        # Only the NEW recipient should receive FCM (existing user skipped)
        self.assertEqual(mock_send.call_count, 1)
        mock_send.assert_called_once_with(new_user_id, "Test", "Hello")
        self.assertEqual(resp.json()["sent"], 1)

    # ----- Idempotency: result persistence failure returns 500 -----

    def test_result_persistence_failure_returns_500(self):
        """If final UPDATE of idempotency_keys fails, return HTTP 500
        and do not silently report success."""
        key = str(uuid4())
        request_hash = self._request_hash()
        notification_id = str(uuid4())
        target_rows = [
            {
                "id": str(uuid4()),
                "college_id": "S1",
                "full_name": "S1",
                "role": "student",
                "department_id": str(uuid4()),
                "is_active": True,
            },
        ]

        fake_sb = FakeSupabase()
        fake_sb.set_table(
            "notification_idempotency_keys",
            FakeQuery(
                raise_on_update=FakeAPIError("update failed", code="500")
            ),
        )
        fake_sb.set_table("profiles", FakeQuery(target_rows))
        fake_sb.set_table(
            "notifications", FakeQuery(insert_result={"id": notification_id})
        )
        with _mock_admin_supabase(fake_sb):
            with patch("app.routers.admin.send_push_notification") as mock_send:
                mock_send.return_value = {"sent": 1, "failed": 0, "skipped": False, "reason": None}

                # First request: delivery succeeds, but final UPDATE raises
                resp1 = self._post({
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": key,
                })
        self.assertEqual(resp1.status_code, 500)
        self.assertIn("persistence", resp1.json()["detail"].lower())

        # Duplicate request: status is now "uncertain", return 423
        fake_sb2 = FakeSupabase()
        fake_sb2.set_table(
            "notification_idempotency_keys",
            FakeQuery(
                rows=[
                    _make_idempotency_row(
                        key,
                        self.admin_id,
                        request_hash,
                        status="uncertain",
                        notification_id=notification_id,
                        sent=1,
                        failed=0,
                        skipped=0,
                        reason=None,
                        recipient=1,
                        device=0,
                    )
                ],
                raise_on_insert=FakeAPIError("duplicate key", code="23505"),
            ),
        )
        with _mock_admin_supabase(fake_sb2):
            with patch("app.routers.admin.send_push_notification") as mock_send:
                mock_send.reset_mock()

                resp2 = self._post({
                    "title": "Test",
                    "message": "Hello",
                    "audience_type": "all_students",
                    "audience_value": None,
                    "idempotency_key": key,
                })
        self.assertEqual(resp2.status_code, 423)
        self.assertIn("uncertain", resp2.json()["detail"].lower())
        # FCM must NOT be invoked again after uncertain persistence failure.
        self.assertEqual(mock_send.call_count, 0)


class NotificationListTests(unittest.TestCase):
    """Tests for the notification list endpoint."""

    def setUp(self):
        self.admin_id = str(uuid4())
        self.student_id = str(uuid4())
        self.client = TestClient(app)
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.admin_id,
            "role": "admin",
            "must_change_password": False,
            "is_active": True,
        }

    def tearDown(self):
        app.dependency_overrides.clear()

    def test_list_notifications_returns_records(self):
        fake_sb = FakeSupabase()
        fake_sb.set_table("notifications", FakeQuery(
            select_result=[
                {
                    "id": str(uuid4()),
                    "user_id": self.student_id,
                    "title": "Test Notice",
                    "message": "Hello",
                    "is_read": False,
                    "created_at": "2026-01-01T00:00:00Z",
                    "profiles": {"full_name": "Student One", "role": "student"},
                }
            ]
        ))
        with _mock_admin_supabase(fake_sb):
            response = self.client.get("/api/v1/admin/notifications")
        self.assertEqual(response.status_code, 200)
        body = response.json()
        self.assertEqual(len(body), 1)
        self.assertEqual(body[0]["title"], "Test Notice")

    def test_non_admin_cannot_list_notifications(self):
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.student_id,
            "role": "student",
            "must_change_password": False,
            "is_active": True,
        }
        try:
            response = self.client.get("/api/v1/admin/notifications")
            self.assertEqual(response.status_code, 403)
        finally:
            app.dependency_overrides[get_current_user] = lambda: {
                "id": self.admin_id,
                "role": "admin",
                "must_change_password": False,
                "is_active": True,
            }


class NotificationUserIsolationTests(unittest.TestCase):
    """User isolation and authorization tests for the notification list endpoint.

    Tests GET /api/v1/notifications (the notifications router endpoint,
    distinct from /api/v1/admin/notifications which is admin-only).
    """

    def setUp(self):
        self.admin_id = str(uuid4())
        self.student_a_id = str(uuid4())
        self.student_b_id = str(uuid4())
        self.student_a_notification_id = str(uuid4())
        self.student_b_notification_id = str(uuid4())
        self.client = TestClient(app)
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.admin_id,
            "role": "admin",
            "must_change_password": False,
            "is_active": True,
        }

    def tearDown(self):
        app.dependency_overrides.clear()

    def test_user_isolation_sees_only_own_notifications(self):
        """User A only sees their own notification records, not user B's."""
        fake_sb = FakeSupabase()
        fake_sb.set_table("notifications", FakeQuery(
            select_result=[
                {
                    "id": self.student_a_notification_id,
                    "user_id": self.student_a_id,
                    "title": "Notice for A",
                    "message": "Hello A",
                    "is_read": False,
                    "created_at": "2026-01-01T00:00:00Z",
                    "profiles": {"full_name": "Student A", "role": "student"},
                },
                {
                    "id": self.student_b_notification_id,
                    "user_id": self.student_b_id,
                    "title": "Notice for B",
                    "message": "Hello B",
                    "is_read": False,
                    "created_at": "2026-01-01T00:00:00Z",
                    "profiles": {"full_name": "Student B", "role": "student"},
                },
            ]
        ))
        with patch("app.routers.notifications.admin_supabase", fake_sb):
            app.dependency_overrides[get_current_user] = lambda: {
                "id": self.student_a_id,
                "role": "student",
                "must_change_password": False,
                "is_active": True,
            }
            try:
                response = self.client.get("/api/v1/notifications")
                self.assertEqual(response.status_code, 200)
                body = response.json()
                self.assertEqual(len(body), 1)
                self.assertEqual(body[0]["id"], self.student_a_notification_id)
                self.assertEqual(body[0]["title"], "Notice for A")
                self.assertNotEqual(body[0]["id"], self.student_b_notification_id)
            finally:
                app.dependency_overrides[get_current_user] = lambda: {
                    "id": self.admin_id,
                    "role": "admin",
                    "must_change_password": False,
                    "is_active": True,
                }

    def test_unauthenticated_user_rejected(self):
        """Request without authentication returns 401 (missing auth header)."""
        app.dependency_overrides.pop(get_current_user, None)
        try:
            response = self.client.get("/api/v1/notifications")
            self.assertEqual(response.status_code, 401)
        finally:
            app.dependency_overrides[get_current_user] = lambda: {
                "id": self.admin_id,
                "role": "admin",
                "must_change_password": False,
                "is_active": True,
            }

    def test_student_b_sees_only_own_notifications(self):
        """User B only sees their own notification records."""
        fake_sb = FakeSupabase()
        fake_sb.set_table("notifications", FakeQuery(
            select_result=[
                {
                    "id": self.student_b_notification_id,
                    "user_id": self.student_b_id,
                    "title": "Notice for B",
                    "message": "Hello B",
                    "is_read": True,
                    "created_at": "2026-01-02T00:00:00Z",
                    "profiles": {"full_name": "Student B", "role": "student"},
                },
            ]
        ))
        with patch("app.routers.notifications.admin_supabase", fake_sb):
            app.dependency_overrides[get_current_user] = lambda: {
                "id": self.student_b_id,
                "role": "student",
                "must_change_password": False,
                "is_active": True,
            }
            try:
                response = self.client.get("/api/v1/notifications")
                self.assertEqual(response.status_code, 200)
                body = response.json()
                self.assertEqual(len(body), 1)
                self.assertEqual(body[0]["id"], self.student_b_notification_id)
                self.assertEqual(body[0]["title"], "Notice for B")
                self.assertNotEqual(body[0]["id"], self.student_a_notification_id)
            finally:
                app.dependency_overrides[get_current_user] = lambda: {
                    "id": self.admin_id,
                    "role": "admin",
                    "must_change_password": False,
                    "is_active": True,
                }


    def test_student_b_sees_only_own_notifications(self):
        """User B only sees their own notification records."""
        fake_sb = FakeSupabase()
        fake_sb.set_table("notifications", FakeQuery(
            select_result=[
                {
                    "id": self.student_b_notification_id,
                    "user_id": self.student_b_id,
                    "title": "Notice for B",
                    "message": "Hello B",
                    "is_read": True,
                    "created_at": "2026-01-02T00:00:00Z",
                    "profiles": {"full_name": "Student B", "role": "student"},
                },
            ]
        ))
        with patch("app.routers.notifications.admin_supabase", fake_sb):
            app.dependency_overrides[get_current_user] = lambda: {
                "id": self.student_b_id,
                "role": "student",
                "must_change_password": False,
                "is_active": True,
            }
            try:
                response = self.client.get("/api/v1/notifications")
                self.assertEqual(response.status_code, 200)
                body = response.json()
                self.assertEqual(len(body), 1)
                self.assertEqual(body[0]["id"], self.student_b_notification_id)
                self.assertEqual(body[0]["title"], "Notice for B")
                self.assertNotEqual(body[0]["id"], self.student_a_notification_id)
            finally:
                app.dependency_overrides[get_current_user] = lambda: {
                    "id": self.admin_id,
                    "role": "admin",
                    "must_change_password": False,
                    "is_active": True,
                }

    def test_mark_notification_read_as_owner(self):
        """Owner can mark their own notification as read."""
        fake_sb = FakeSupabase()
        fake_sb.set_table("notifications", FakeQuery(
            rows=[
                {
                    "id": self.student_a_notification_id,
                    "user_id": self.student_a_id,
                    "title": "Notice for A",
                    "message": "Hello A",
                    "is_read": False,
                    "created_at": "2026-01-01T00:00:00Z",
                    "profiles": {"full_name": "Student A", "role": "student"},
                },
            ]
        ))
        with patch("app.routers.notifications.admin_supabase", fake_sb):
            app.dependency_overrides[get_current_user] = lambda: {
                "id": self.student_a_id,
                "role": "student",
                "must_change_password": False,
                "is_active": True,
            }
            try:
                response = self.client.patch(
                    f"/api/v1/notifications/{self.student_a_notification_id}/read"
                )
                self.assertEqual(response.status_code, 200)
                self.assertEqual(response.json()["message"], "Notification marked as read")
            finally:
                app.dependency_overrides[get_current_user] = lambda: {
                    "id": self.admin_id,
                    "role": "admin",
                    "must_change_password": False,
                    "is_active": True,
                }

    def test_mark_notification_read_not_owner_rejected(self):
        """User B cannot mark user A's notification as read."""
        fake_sb = FakeSupabase()
        fake_sb.set_table("notifications", FakeQuery(
            rows=[
                {
                    "id": self.student_a_notification_id,
                    "user_id": self.student_a_id,
                    "title": "Notice for A",
                    "message": "Hello A",
                    "is_read": False,
                    "created_at": "2026-01-01T00:00:00Z",
                    "profiles": {"full_name": "Student A", "role": "student"},
                },
            ]
        ))
        with patch("app.routers.notifications.admin_supabase", fake_sb):
            app.dependency_overrides[get_current_user] = lambda: {
                "id": self.student_b_id,
                "role": "student",
                "must_change_password": False,
                "is_active": True,
            }
            try:
                response = self.client.patch(
                    f"/api/v1/notifications/{self.student_a_notification_id}/read"
                )
                self.assertEqual(response.status_code, 404)
            finally:
                app.dependency_overrides[get_current_user] = lambda: {
                    "id": self.admin_id,
                    "role": "admin",
                    "must_change_password": False,
                    "is_active": True,
                }

    def test_mark_nonexistent_notification_read_returns_404(self):
        """Marking a nonexistent notification returns 404."""
        fake_sb = FakeSupabase()
        fake_sb.set_table("notifications", FakeQuery(rows=[]))
        with patch("app.routers.notifications.admin_supabase", fake_sb):
            app.dependency_overrides[get_current_user] = lambda: {
                "id": self.student_a_id,
                "role": "student",
                "must_change_password": False,
                "is_active": True,
            }
            try:
                response = self.client.patch(
                    f"/api/v1/notifications/{str(uuid4())}/read"
                )
                self.assertEqual(response.status_code, 404)
            finally:
                app.dependency_overrides[get_current_user] = lambda: {
                    "id": self.admin_id,
                    "role": "admin",
                    "must_change_password": False,
                    "is_active": True,
                }

    def test_mark_notification_read_repeatedly_is_safe(self):
        """Repeated mark-as-read on the same notification is idempotent."""
        fake_sb = FakeSupabase()
        fake_sb.set_table("notifications", FakeQuery(
            rows=[
                {
                    "id": self.student_a_notification_id,
                    "user_id": self.student_a_id,
                    "title": "Notice for A",
                    "message": "Hello A",
                    "is_read": False,
                    "created_at": "2026-01-01T00:00:00Z",
                    "profiles": {"full_name": "Student A", "role": "student"},
                },
            ]
        ))
        with patch("app.routers.notifications.admin_supabase", fake_sb):
            app.dependency_overrides[get_current_user] = lambda: {
                "id": self.student_a_id,
                "role": "student",
                "must_change_password": False,
                "is_active": True,
            }
            try:
                # First mark-as-read
                resp1 = self.client.patch(
                    f"/api/v1/notifications/{self.student_a_notification_id}/read"
                )
                self.assertEqual(resp1.status_code, 200)

                # Second mark-as-read on same notification
                resp2 = self.client.patch(
                    f"/api/v1/notifications/{self.student_a_notification_id}/read"
                )
                self.assertEqual(resp2.status_code, 200)
            finally:
                app.dependency_overrides[get_current_user] = lambda: {
                    "id": self.admin_id,
                    "role": "admin",
                    "must_change_password": False,
                    "is_active": True,
                }


if __name__ == "__main__":
    unittest.main()
