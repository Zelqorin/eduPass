import sys
import unittest
from datetime import datetime, time, timedelta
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
from app.routers.dashboard import REPORTING_TIMEZONE  # noqa: E402


class AdminDashboardTests(unittest.TestCase):
    def setUp(self):
        self.department_id = str(uuid4())
        self.other_department_id = str(uuid4())
        self.year_id = str(uuid4())
        self.other_year_id = str(uuid4())
        self.section_id = str(uuid4())
        self.other_section_id = str(uuid4())
        app.dependency_overrides[get_current_user] = lambda: {
            "id": str(uuid4()),
            "role": "admin",
            "must_change_password": False,
            "is_active": True,
        }
        self.client = TestClient(app)

    def tearDown(self):
        app.dependency_overrides.clear()

    @patch("app.routers.dashboard.admin_supabase")
    def test_admin_dashboard_groups_today_requests_by_department_and_year(
        self,
        mock_supabase,
    ):
        departments_query = MagicMock()
        departments_query.select.return_value.order.return_value.execute.return_value = (
            SimpleNamespace(data=[
                {
                    "id": self.department_id,
                    "name": "Computer Science",
                    "code": "CSE",
                },
                {
                    "id": self.other_department_id,
                    "name": "Electrical Engineering",
                    "code": "EEE",
                },
            ])
        )
        years_query = MagicMock()
        years_query.select.return_value.order.return_value.execute.return_value = (
            SimpleNamespace(data=[
                {"id": self.year_id, "name": "2026-27"},
                {"id": self.other_year_id, "name": "2025-26"},
            ])
        )
        sections_query = MagicMock()
        sections_query.select.return_value.execute.return_value = SimpleNamespace(
            data=[
                {
                    "id": self.section_id,
                    "department_id": self.department_id,
                    "academic_year_id": self.year_id,
                },
                {
                    "id": self.other_section_id,
                    "department_id": self.other_department_id,
                    "academic_year_id": self.year_id,
                },
            ]
        )
        requests_query = MagicMock()
        requests_query.select.return_value.gte.return_value.lt.return_value.in_.return_value.execute.return_value = (
            SimpleNamespace(data=[
                {"section_id": self.section_id, "status": "pending"},
                {"section_id": self.section_id, "status": "approved"},
                {"section_id": self.other_section_id, "status": "pending"},
                {"section_id": self.section_id, "status": "rejected"},
            ])
        )
        mock_supabase.table.side_effect = [
            departments_query,
            years_query,
            sections_query,
            requests_query,
        ]

        response = self.client.get("/api/v1/dashboard/admin")

        self.assertEqual(response.status_code, 200)
        body = response.json()
        self.assertEqual(body["timezone"], "Asia/Kolkata")
        self.assertEqual(body["departments"][0]["pending_requests"], 1)
        self.assertEqual(body["departments"][0]["approved_requests"], 1)
        self.assertEqual(
            body["departments"][0]["academic_years"],
            [
                {
                    "academic_year_id": self.year_id,
                    "academic_year_name": "2026-27",
                    "pending_requests": 1,
                    "approved_requests": 1,
                },
                {
                    "academic_year_id": self.other_year_id,
                    "academic_year_name": "2025-26",
                    "pending_requests": 0,
                    "approved_requests": 0,
                },
            ],
        )
        gte_args = requests_query.select.return_value.gte.call_args.args
        lt_args = requests_query.select.return_value.gte.return_value.lt.call_args.args
        self.assertEqual(gte_args[0], "submitted_at")
        self.assertEqual(lt_args[0], "submitted_at")
        start_local = datetime.fromisoformat(gte_args[1]).astimezone(
            REPORTING_TIMEZONE
        )
        end_local = datetime.fromisoformat(lt_args[1]).astimezone(
            REPORTING_TIMEZONE
        )
        self.assertEqual(start_local.date().isoformat(), body["report_date"])
        self.assertEqual(start_local.time().replace(tzinfo=None), time.min)
        self.assertEqual(end_local - start_local, timedelta(days=1))
        requests_query.select.return_value.gte.return_value.lt.return_value.in_.assert_called_once_with(
            "status",
            ["pending", "approved"],
        )

    @patch("app.routers.dashboard.admin_supabase")
    def test_admin_dashboard_is_admin_only(self, mock_supabase):
        app.dependency_overrides[get_current_user] = lambda: {
            "id": str(uuid4()),
            "role": "hod",
            "must_change_password": False,
            "is_active": True,
        }

        response = self.client.get("/api/v1/dashboard/admin")

        self.assertEqual(response.status_code, 403)
        mock_supabase.table.assert_not_called()


if __name__ == "__main__":
    unittest.main()
