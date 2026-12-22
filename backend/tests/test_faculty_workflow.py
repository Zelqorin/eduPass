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
    def __init__(self, data):
        self._data = data

    def select(self, *args, **kwargs):
        return self

    def eq(self, *args, **kwargs):
        return self

    def in_(self, *args, **kwargs):
        return self

    def order(self, *args, **kwargs):
        return self

    def maybe_single(self):
        return self

    def execute(self):
        return SimpleNamespace(data=self._data)


class FacultyWorkflowTests(unittest.TestCase):
    def setUp(self):
        self.faculty_id = str(uuid4())
        self.dept_id = str(uuid4())
        self.section_id = str(uuid4())
        self.other_section_id = str(uuid4())
        self.type_id = str(uuid4())
        self.internship_type_id = str(uuid4())
        self.request_id = str(uuid4())
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.faculty_id,
            "college_id": "FAC-CSE-014",
            "full_name": "Dr. Meera Rao",
            "role": "faculty",
            "department_id": self.dept_id,
            "must_change_password": False,
            "is_active": True,
        }
        self.client = TestClient(app)

    def tearDown(self):
        app.dependency_overrides.clear()

    @patch("app.routers.faculty.admin_supabase")
    def test_faculty_dashboard_computes_real_counts_and_attention(self, mock_sb):
        now = datetime.now(timezone.utc)

        def table_side_effect(name):
            if name == "faculty_section_assignments":
                return FakeQuery([{"section_id": self.section_id}])
            if name == "departments":
                return FakeQuery({"name": "Computer Science & Engineering"})
            if name == "permission_requests":
                return FakeQuery([
                    {
                        "id": self.request_id,
                        "student_id": str(uuid4()),
                        "section_id": self.section_id,
                        "permission_type_id": self.internship_type_id,
                        "reason": "Internship orientation",
                        "destination": "Nexora",
                        "organization_name": "Nexora Labs",
                        "contact_number": "9876543210",
                        "start_at": (now + timedelta(hours=2)).isoformat(),
                        "end_at": (now + timedelta(hours=5)).isoformat(),
                        "status": "pending",
                        "current_step_order": 1,
                        "submitted_at": now.isoformat(),
                        "created_at": now.isoformat(),
                        "permission_types": {"code": "INTERNSHIP", "name": "Internship"},
                        "students": {"roll_number": "22CSE1047", "semester": 5, "profiles": {"full_name": "Arjun Kumar"}},
                        "sections": {"name": "B", "departments": {"name": "CSE"}, "academic_years": {"name": "2026-27"}},
                    },
                    {
                        "id": str(uuid4()),
                        "student_id": str(uuid4()),
                        "section_id": self.section_id,
                        "permission_type_id": self.type_id,
                        "reason": "Active workshop",
                        "destination": "TechHub",
                        "organization_name": "TechHub",
                        "contact_number": None,
                        "start_at": (now - timedelta(hours=1)).isoformat(),
                        "end_at": (now + timedelta(hours=2)).isoformat(),
                        "status": "approved",
                        "current_step_order": 2,
                        "submitted_at": now.isoformat(),
                        "created_at": now.isoformat(),
                        "permission_types": {"code": "WORKSHOP_SEMINAR", "name": "Workshop / Seminar"},
                        "students": {"roll_number": "22CSE1048", "semester": 5, "profiles": {"full_name": "Kiran Nair"}},
                        "sections": {"name": "B", "departments": {"name": "CSE"}, "academic_years": {"name": "2026-27"}},
                    },
                ])
            if name == "permission_workflow_steps":
                return FakeQuery([
                    {"permission_type_id": self.internship_type_id, "step_order": 1, "approver_role": "faculty"},
                    {"permission_type_id": self.internship_type_id, "step_order": 2, "approver_role": "hod"},
                    {"permission_type_id": self.internship_type_id, "step_order": 3, "approver_role": "principal"},
                    {"permission_type_id": self.type_id, "step_order": 1, "approver_role": "faculty"},
                    {"permission_type_id": self.type_id, "step_order": 2, "approver_role": "hod"},
                ])
            return FakeQuery([])

        mock_sb.table.side_effect = table_side_effect

        res = self.client.get("/api/v1/faculty/dashboard")
        self.assertEqual(res.status_code, 200)
        body = res.json()
        self.assertEqual(body["assigned_sections"], 1)
        self.assertEqual(body["pending_requests"], 1)
        self.assertEqual(body["approved_requests"], 1)
        self.assertEqual(body["currently_outside"], 1)
        self.assertEqual(len(body["attention_requests"]), 1)
        self.assertTrue(body["attention_requests"][0]["requires_principal"])

    @patch("app.routers.faculty.admin_supabase")
    def test_faculty_requests_forbids_unassigned_section(self, mock_sb):
        mock_sb.table.return_value = FakeQuery([{"section_id": self.section_id}])
        res = self.client.get(f"/api/v1/faculty/requests?section_id={self.other_section_id}")
        self.assertEqual(res.status_code, 403)

    @patch("app.routers.faculty.admin_supabase")
    def test_faculty_decision_requires_rejection_reason(self, mock_sb):
        res = self.client.post(
            f"/api/v1/faculty/requests/{self.request_id}/decision",
            json={"decision": "rejected", "remarks": "   "},
        )
        self.assertEqual(res.status_code, 400)
        mock_sb.rpc.assert_not_called()

    @patch("app.routers.faculty.admin_supabase")
    def test_faculty_decision_calls_atomic_rpc(self, mock_sb):
        mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
            data={"status": "pending", "next_approver": "hod"}
        )
        res = self.client.post(
            f"/api/v1/faculty/requests/{self.request_id}/decision",
            json={"decision": "approved", "remarks": "Verified offer letter"},
        )
        self.assertEqual(res.status_code, 200)
        self.assertEqual(res.json()["next_approver"], "hod")
        mock_sb.rpc.assert_called_once_with(
            "process_permission_approval",
            {
                "p_request_id": self.request_id,
                "p_actor_id": self.faculty_id,
                "p_decision": "approved",
                "p_remarks": "Verified offer letter",
            },
        )


if __name__ == "__main__":
    unittest.main()
