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
    """Simulates Supabase query chaining for device_tokens table."""

    def __init__(self, rows=None, should_fail=False):
        self._rows = rows or []
        self._should_fail = should_fail
        self._filters = {}

    def select(self, *args, **kwargs):
        return self

    def delete(self):
        return self

    def eq(self, col, val):
        self._filters[col] = val
        return self

    def maybe_single(self):
        return self

    def execute(self):
        if self._should_fail:
            raise Exception("Database connection failed")
        # Simulate delete: return rows matching all filters
        matched = [
            r for r in self._rows
            if all(r.get(k) == v for k, v in self._filters.items())
        ]
        # For delete operations, remove matched rows from the store
        if self._filters:
            self._rows = [
                r for r in self._rows
                if not all(r.get(k) == v for k, v in self._filters.items())
            ]
        return SimpleNamespace(data=matched)


class DeviceUnregisterTests(unittest.TestCase):
    """Security tests for the device token unregister endpoint."""

    def setUp(self):
        self.user_id = str(uuid4())
        self.other_user_id = str(uuid4())
        self.fcm_token = "fcm-token-" + str(uuid4()).replace("-", "")
        self.other_token = "fcm-token-" + str(uuid4()).replace("-", "")
        self.client = TestClient(app)
        # Override the auth dependency to return a known user
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.user_id,
            "role": "student",
            "must_change_password": False,
            "is_active": True,
        }

    def tearDown(self):
        app.dependency_overrides.clear()

    def _delete(self, path, data, headers=None, user_override=None):
        """Helper to send DELETE with JSON body."""
        if user_override is not None:
            app.dependency_overrides[get_current_user] = lambda: user_override
        try:
            return self.client.request(
                "DELETE",
                path,
                json=data,
                headers=headers or {},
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
        """Owner can unregister their own device token."""
        rows = [
            {"id": str(uuid4()), "user_id": self.user_id, "fcm_token": self.fcm_token, "device_type": "android"}
        ]
        mock_sb.table.return_value = FakeQuery(rows)

        response = self._delete(
            "/api/v1/devices/unregister",
            {"fcm_token": self.fcm_token},
        )

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["message"], "Device unregistered successfully")

    @patch("app.routers.devices.admin_supabase")
    def test_unregister_by_different_user_idempotent(self, mock_sb):
        """Different user's delete matches 0 rows but returns success (idempotent)."""
        rows = [
            {"id": str(uuid4()), "user_id": self.user_id, "fcm_token": self.fcm_token, "device_type": "android"}
        ]
        mock_sb.table.return_value = FakeQuery(rows)

        response = self._delete(
            "/api/v1/devices/unregister",
            {"fcm_token": self.fcm_token},
            user_override={"id": self.other_user_id, "role": "student", "must_change_password": False, "is_active": True},
        )

        # Idempotent: even though token belongs to another user, delete matches 0 rows
        # and returns success
        self.assertEqual(response.status_code, 200)

    @patch("app.routers.devices.admin_supabase")
    def test_missing_fcm_token_rejected(self, mock_sb):
        """Request without fcm_token returns 422 validation error."""
        response = self._delete(
            "/api/v1/devices/unregister",
            {},
        )

        self.assertEqual(response.status_code, 422)

    @patch("app.routers.devices.admin_supabase")
    def test_already_unregistered_token_idempotent(self, mock_sb):
        """Unregistering a token that doesn't exist returns success (idempotent)."""
        # Empty rows - token not in database
        mock_sb.table.return_value = FakeQuery([])

        response = self._delete(
            "/api/v1/devices/unregister",
            {"fcm_token": self.fcm_token},
        )

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["message"], "Device unregistered successfully")

    @patch("app.routers.devices.admin_supabase")
    def test_database_failure_returns_500(self, mock_sb):
        """Database failure returns 500 without crashing."""
        mock_sb.table.return_value = FakeQuery(should_fail=True)

        response = self._delete(
            "/api/v1/devices/unregister",
            {"fcm_token": self.fcm_token},
        )

        self.assertEqual(response.status_code, 500)

    @patch("app.routers.devices.admin_supabase")
    def test_unregister_only_deletes_matching_user_token(self, mock_sb):
        """Deleting a token only removes rows matching both fcm_token and user_id."""
        rows = [
            {"id": str(uuid4()), "user_id": self.user_id, "fcm_token": self.fcm_token, "device_type": "android"},
            {"id": str(uuid4()), "user_id": self.other_user_id, "fcm_token": self.other_token, "device_type": "android"},
        ]
        fake_query = FakeQuery(rows)
        mock_sb.table.return_value = fake_query

        response = self._delete(
            "/api/v1/devices/unregister",
            {"fcm_token": self.fcm_token},
        )

        self.assertEqual(response.status_code, 200)
        # Verify the other user's token still exists in the fake store
        remaining_tokens = [r["fcm_token"] for r in fake_query._rows]
        self.assertIn(self.other_token, remaining_tokens)
        self.assertNotIn(self.fcm_token, remaining_tokens)


if __name__ == "__main__":
    unittest.main()
