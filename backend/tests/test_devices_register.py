import sys
import unittest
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


class FakeQuery:
    """Simulates Supabase query chaining for device registration tests."""

    def __init__(self, rows=None, should_fail=False):
        self._rows = rows or []
        self._should_fail = should_fail
        self._filters = {}

    def _copy(self, **overrides):
        return FakeQuery(
            rows=overrides.get("rows", self._rows),
            should_fail=overrides.get("should_fail", self._should_fail),
            filters=overrides.get("filters", self._filters),
        )

    def select(self, *args, **kwargs):
        return self._copy()

    def insert(self, data):
        new = self._copy()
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

    def execute(self):
        if self._should_fail:
            raise Exception("Database connection failed")

        if getattr(self, "_maybe_single", False):
            matched = [r for r in self._rows if self._matches(r)]
            return SimpleNamespace(data=matched[0] if matched else None)

        matched = [r for r in self._rows if self._matches(r)]
        return SimpleNamespace(data=matched)

    def _matches(self, row):
        for col, val in self._filters.items():
            if row.get(col) != val:
                return False
        return True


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


class DeviceRegisterTests(unittest.TestCase):
    """Tests for the device token registration endpoint."""

    def setUp(self):
        self.user_id = str(uuid4())
        self.fcm_token = "fcm-token-" + str(uuid4()).replace("-", "")
        self.client = TestClient(app)
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.user_id,
            "role": "student",
            "must_change_password": False,
            "is_active": True,
        }

    def tearDown(self):
        app.dependency_overrides.clear()

    def _post(self, path, data, headers=None):
        return self.client.request(
            "POST",
            path,
            json=data,
            headers={"Content-Type": "application/json", **(headers or {})},
        )

    # ------------------------------------------------------------------
    # BATCH 10B: Registration exception is logged and returns HTTP 500
    # ------------------------------------------------------------------

    @patch("app.routers.devices.admin_supabase")
    @patch("app.routers.devices.logger")
    def test_registration_exception_logged_and_returns_500(
        self, mock_logger, mock_sb
    ):
        """TASK: When the Supabase insert raises, logger.exception is called
        with the user ID (not the FCM token), and the endpoint still returns
        HTTP 500."""
        # Make the duplicate-check SELECT raise so we reach the except block.
        mock_sb.table.return_value.select.return_value.eq.return_value.maybe_single.return_value.execute.side_effect = (
            Exception("Database connection failed")
        )

        response = self._post(
            "/api/v1/devices/register",
            {
                "fcm_token": self.fcm_token,
                "device_type": "android",
            },
        )

        # Endpoint still returns HTTP 500
        self.assertEqual(response.status_code, 500)
        self.assertEqual(
            response.json()["detail"], "Device registration failed"
        )

        # logger.exception was called exactly once
        mock_logger.exception.assert_called_once()
        log_args = mock_logger.exception.call_args[0]
        log_message = " ".join(str(a) for a in log_args)

        # User ID is present in the log
        self.assertIn("Device registration failed", log_message)
        self.assertIn(self.user_id, log_message)

        # FCM token must NOT be logged
        self.assertNotIn(self.fcm_token, log_message)


if __name__ == "__main__":
    unittest.main()
