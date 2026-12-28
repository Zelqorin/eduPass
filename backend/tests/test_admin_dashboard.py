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
        today = datetime.now(REPORTING_TIMEZONE).date()
        now_local = datetime.combine(today, time(hour=10), tzinfo=REPORTING_TIMEZONE)
        today_iso = now_local.isoformat()
        yesterday_iso = (now_local - timedelta(days=1)).isoformat()

        def _make_chain(data, count=None):
            q = MagicMock()
            q.select.return_value = q
            q.eq.return_value = q
            q.in_.return_value = q
            q.order.return_value = q
            q.limit.return_value = q
            q.execute.return_value = SimpleNamespace(data=data, count=count)
            return q

        departments_data = [
            {"id": self.department_id, "name": "Computer Science", "code": "CSE", "created_at": today_iso},
            {"id": self.other_department_id, "name": "Electrical Engineering", "code": "EEE", "created_at": today_iso},
        ]
        years_data = [
            {"id": self.year_id, "name": "2026-27", "is_active": True, "created_at": today_iso},
            {"id": self.other_year_id, "name": "2025-26", "is_active": False, "created_at": yesterday_iso},
        ]
        sections_data = [
            {"id": self.section_id, "name": "A", "department_id": self.department_id, "academic_year_id": self.year_id, "created_at": today_iso},
            {"id": self.other_section_id, "name": "B", "department_id": self.other_department_id, "academic_year_id": self.year_id, "created_at": today_iso},
        ]
        requests_data = [
            {"section_id": self.section_id, "status": "pending", "submitted_at": today_iso},
            {"section_id": self.section_id, "status": "approved", "submitted_at": today_iso},
            {"section_id": self.other_section_id, "status": "pending", "submitted_at": today_iso},
            {"section_id": self.section_id, "status": "rejected", "submitted_at": yesterday_iso},
        ]
        profiles_data = [
            {"id": str(uuid4()), "college_id": "STU01", "full_name": "Aarav", "role": "student", "department_id": self.department_id, "is_active": True, "created_at": today_iso, "updated_at": today_iso},
            {"id": str(uuid4()), "college_id": "FAC01", "full_name": "Mira", "role": "faculty", "department_id": self.department_id, "is_active": True, "created_at": today_iso, "updated_at": today_iso},
            {"id": str(uuid4()), "college_id": "HOD01", "full_name": "Dr. Rao", "role": "hod", "department_id": self.department_id, "is_active": True, "created_at": today_iso, "updated_at": today_iso},
        ]

        # Count queries run after initial departments, years, sections fetches.
        calls = {"permission_requests": 0, "profiles": 0}

        def table_side_effect(name):
            if name == "departments":
                return _make_chain(departments_data)
            if name == "academic_years":
                return _make_chain(years_data)
            if name == "sections":
                return _make_chain(sections_data)
            if name == "profiles":
                calls["profiles"] += 1
                if calls["profiles"] == 1:
                    return _make_chain([], count=1)  # students
                if calls["profiles"] == 2:
                    return _make_chain([], count=1)  # faculty
                if calls["profiles"] == 3:
                    return _make_chain([], count=1)  # hods
                return _make_chain(profiles_data)
            if name == "permission_requests":
                calls["permission_requests"] += 1
                if calls["permission_requests"] == 1:
                    return _make_chain([], count=2)  # pending
                if calls["permission_requests"] == 2:
                    return _make_chain([], count=1)  # approved
                if calls["permission_requests"] == 3:
                    return _make_chain([], count=1)  # rejected
                return _make_chain(requests_data)
            return _make_chain([])

        mock_supabase.table.side_effect = table_side_effect

        response = self.client.get("/api/v1/dashboard/admin")

        self.assertEqual(response.status_code, 200)
        body = response.json()
        self.assertEqual(body["timezone"], "Asia/Kolkata")
        self.assertEqual(body["totals"], {
            "students": 1,
            "faculty": 1,
            "hods": 1,
            "departments": 2,
            "pending_permissions": 2,
            "approved_permissions": 1,
            "rejected_permissions": 1,
        })
        cse = body["departments"][0]
        self.assertEqual(cse["pending_requests"], 1)
        self.assertEqual(cse["approved_requests"], 1)
        self.assertEqual(cse["rejected_requests"], 0)
        self.assertEqual(cse["total_rejected_requests"], 1)
        self.assertEqual(cse["student_count"], 1)
        self.assertEqual(cse["faculty_count"], 1)
        self.assertEqual(cse["hod_count"], 1)
        self.assertEqual(len(cse["academic_years"]), 2)
        self.assertEqual(cse["academic_years"][0]["pending_requests"], 1)
        self.assertEqual(cse["academic_years"][0]["approved_requests"], 1)
        self.assertEqual(cse["academic_years"][0]["total_rejected_requests"], 1)
        self.assertTrue(len(body["recent_activity"]) > 0)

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
