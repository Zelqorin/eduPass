import sys
import unittest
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


class AdminPermissionRequestTests(unittest.TestCase):
    def setUp(self):
        self.request_id = str(uuid4())
        self.student_id = str(uuid4())
        app.dependency_overrides[get_current_user] = lambda: {
            "id": str(uuid4()),
            "role": "admin",
            "must_change_password": False,
            "is_active": True,
        }
        self.client = TestClient(app)

    def tearDown(self):
        app.dependency_overrides.clear()

    @patch("app.routers.admin.admin_supabase")
    def test_admin_gets_ten_latest_pending_requests_with_context(
        self,
        mock_supabase,
    ):
        query = MagicMock()
        query.select.return_value.eq.return_value.order.return_value.limit.return_value.execute.return_value = (
            SimpleNamespace(data=[{
                "id": self.request_id,
                "student_id": self.student_id,
                "reason": "Family event",
                "destination": None,
                "organization_name": "Family home",
                "start_at": "2026-12-25T10:00:00+05:30",
                "end_at": "2026-12-25T14:00:00+05:30",
                "status": "pending",
                "submitted_at": "2026-12-24T09:30:00+05:30",
                "students": {
                    "roll_number": "26CSE001",
                    "semester": 1,
                    "profiles": {"full_name": "Aarav Rao"},
                },
                "sections": {
                    "name": "A",
                    "departments": {"name": "Computer Science", "code": "CSE"},
                    "academic_years": {"name": "2026-27"},
                },
                "permission_types": [{"name": "Outing"}],
            }])
        )
        mock_supabase.table.return_value = query

        response = self.client.get(
            "/api/v1/admin/permission-requests/latest-pending"
        )

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json(), [{
            "id": self.request_id,
            "student_id": self.student_id,
            "student_name": "Aarav Rao",
            "roll_number": "26CSE001",
            "semester": 1,
            "department_name": "Computer Science",
            "department_code": "CSE",
            "section_name": "A",
            "academic_year": "2026-27",
            "permission_type_name": "Outing",
            "reason": "Family event",
            "destination": "Family home",
            "start_at": "2026-12-25T10:00:00+05:30",
            "end_at": "2026-12-25T14:00:00+05:30",
            "status": "pending",
            "submitted_at": "2026-12-24T09:30:00+05:30",
        }])
        selected_columns = query.select.call_args.args[0]
        self.assertIn("id, student_id", selected_columns)
        self.assertIn("profiles!inner(full_name)", selected_columns)
        query.select.return_value.eq.assert_called_once_with(
            "status",
            "pending",
        )
        query.select.return_value.eq.return_value.order.assert_called_once_with(
            "submitted_at",
            desc=True,
        )
        query.select.return_value.eq.return_value.order.return_value.limit.assert_called_once_with(
            10
        )

    @patch("app.routers.admin.admin_supabase")
    def test_latest_pending_requests_are_admin_only(self, mock_supabase):
        app.dependency_overrides[get_current_user] = lambda: {
            "id": str(uuid4()),
            "role": "faculty",
            "must_change_password": False,
            "is_active": True,
        }

        response = self.client.get(
            "/api/v1/admin/permission-requests/latest-pending"
        )

        self.assertEqual(response.status_code, 403)
        mock_supabase.table.assert_not_called()


if __name__ == "__main__":
    unittest.main()
