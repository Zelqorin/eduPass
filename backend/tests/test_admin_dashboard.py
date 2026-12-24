import sys
import unittest
from datetime import datetime, timedelta, timezone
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
    def __init__(self, data):
        self._data = data

    def select(self, *args, **kwargs):
        return self

    def execute(self):
        return SimpleNamespace(data=self._data)


class AdminDashboardTests(unittest.TestCase):
    def setUp(self):
        self.dept_cse = str(uuid4())
        self.dept_ece = str(uuid4())
        self.sec_cse_a = str(uuid4())
        self.sec_ece_a = str(uuid4())
        app.dependency_overrides[get_current_user] = lambda: {
            "id": str(uuid4()),
            "college_id": "ADMIN-001",
            "full_name": "System Admin",
            "role": "admin",
            "department_id": None,
            "must_change_password": False,
            "is_active": True,
        }
        self.client = TestClient(app)

    def tearDown(self):
        app.dependency_overrides.clear()

    @patch("app.routers.dashboard.admin_supabase")
    def test_admin_dashboard_returns_real_metrics_and_breakdowns(self, mock_sb):
        now = datetime.now(timezone.utc)
        today_str = now.date().isoformat()

        def table_side_effect(name):
            if name == "profiles":
                return FakeQuery([
                    {"id": "1", "role": "student", "is_active": True},
                    {"id": "2", "role": "student", "is_active": True},
                    {"id": "3", "role": "student", "is_active": False},
                    {"id": "4", "role": "faculty", "is_active": True},
                    {"id": "5", "role": "hod", "is_active": True},
                ])
            if name == "departments":
                return FakeQuery([
                    {"id": self.dept_cse, "name": "Computer Science", "code": "CSE"},
                    {"id": self.dept_ece, "name": "Electronics", "code": "ECE"},
                ])
            if name == "sections":
                return FakeQuery([
                    {"id": self.sec_cse_a, "department_id": self.dept_cse},
                    {"id": self.sec_ece_a, "department_id": self.dept_ece},
                ])
            if name == "permission_requests":
                return FakeQuery([
                    {
                        "id": "r1",
                        "section_id": self.sec_cse_a,
                        "status": "approved",
                        "start_at": (now - timedelta(hours=1)).isoformat(),
                        "end_at": (now + timedelta(hours=2)).isoformat(),
                        "created_at": now.isoformat(),
                    },
                    {
                        "id": "r2",
                        "section_id": self.sec_cse_a,
                        "status": "pending",
                        "start_at": (now + timedelta(hours=5)).isoformat(),
                        "end_at": (now + timedelta(hours=8)).isoformat(),
                        "created_at": now.isoformat(),
                    },
                    {
                        "id": "r3",
                        "section_id": self.sec_ece_a,
                        "status": "rejected",
                        "start_at": (now - timedelta(days=1)).isoformat(),
                        "end_at": (now - timedelta(hours=20)).isoformat(),
                        "created_at": now.isoformat(),
                    },
                ])
            return FakeQuery([])

        mock_sb.table.side_effect = table_side_effect

        res = self.client.get("/api/v1/dashboard/admin")
        self.assertEqual(res.status_code, 200)
        body = res.json()
        self.assertEqual(body["total_students"], 2)
        self.assertEqual(body["total_faculty"], 1)
        self.assertEqual(body["total_hods"], 1)
        self.assertEqual(body["total_departments"], 2)
        self.assertEqual(body["pending_requests"], 1)
        self.assertEqual(body["approved_requests"], 1)
        self.assertEqual(body["rejected_requests"], 1)
        self.assertEqual(body["currently_outside"], 1)
        self.assertEqual(body["expiring_soon"], 1)
        self.assertEqual(len(body["trends"]), 1)
        self.assertEqual(body["trends"][0]["date"], today_str)
        dept_map = {d["department"]: d for d in body["department_breakdown"]}
        self.assertEqual(dept_map["CSE"], {"department": "CSE", "requests": 2, "outside": 1})
        self.assertEqual(dept_map["ECE"], {"department": "ECE", "requests": 1, "outside": 0})

    def test_admin_dashboard_rejects_non_admin_role(self):
        app.dependency_overrides[get_current_user] = lambda: {
            "id": str(uuid4()),
            "college_id": "FAC-001",
            "full_name": "Faculty Member",
            "role": "faculty",
            "department_id": self.dept_cse,
            "must_change_password": False,
            "is_active": True,
        }
        res = self.client.get("/api/v1/dashboard/admin")
        self.assertEqual(res.status_code, 403)


if __name__ == "__main__":
    unittest.main()
