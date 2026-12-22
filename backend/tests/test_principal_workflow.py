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


class PrincipalWorkflowTests(unittest.TestCase):
    def setUp(self):
        self.principal_id = str(uuid4())
        self.dept_id = str(uuid4())
        self.section_id = str(uuid4())
        self.internship_type_id = str(uuid4())
        self.od_type_id = str(uuid4())
        self.internship_req_id = str(uuid4())
        self.hod_req_id = str(uuid4())
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.principal_id,
            "college_id": "PRIN-001",
            "full_name": "Dr. S. Rao",
            "role": "principal",
            "department_id": None,
            "must_change_password": False,
            "is_active": True,
        }
        self.client = TestClient(app)

    def tearDown(self):
        app.dependency_overrides.clear()

    @patch("app.routers.principal.admin_supabase")
    def test_principal_queue_only_returns_requests_at_principal_stage(self, mock_sb):
        now = datetime.now(timezone.utc)

        def table_side_effect(name):
            if name == "permission_requests":
                return FakeQuery([
                    {
                        "id": self.internship_req_id,
                        "student_id": str(uuid4()),
                        "section_id": self.section_id,
                        "permission_type_id": self.internship_type_id,
                        "reason": "Summer internship",
                        "destination": "Koramangala",
                        "organization_name": "Nexora Labs",
                        "contact_number": "9876543210",
                        "start_at": (now + timedelta(hours=1)).isoformat(),
                        "end_at": (now + timedelta(hours=5)).isoformat(),
                        "status": "pending",
                        "current_step_order": 3,
                        "submitted_at": now.isoformat(),
                        "created_at": now.isoformat(),
                        "permission_types": {"code": "INTERNSHIP", "name": "Internship"},
                        "students": {"roll_number": "22CSE1047", "semester": 5, "profiles": {"full_name": "Arjun Kumar"}},
                        "sections": {
                            "name": "B",
                            "department_id": self.dept_id,
                            "departments": {"name": "Computer Science", "code": "CSE"},
                            "academic_years": {"name": "2026-27"},
                        },
                    },
                    {
                        "id": self.hod_req_id,
                        "student_id": str(uuid4()),
                        "section_id": self.section_id,
                        "permission_type_id": self.od_type_id,
                        "reason": "Workshop",
                        "destination": "Auditorium",
                        "organization_name": "TechHub",
                        "contact_number": None,
                        "start_at": (now + timedelta(hours=2)).isoformat(),
                        "end_at": (now + timedelta(hours=4)).isoformat(),
                        "status": "pending",
                        "current_step_order": 2,
                        "submitted_at": now.isoformat(),
                        "created_at": now.isoformat(),
                        "permission_types": {"code": "OD", "name": "On-Duty (OD)"},
                        "students": {"roll_number": "22CSE1048", "semester": 5, "profiles": {"full_name": "Riya Shah"}},
                        "sections": {
                            "name": "B",
                            "department_id": self.dept_id,
                            "departments": {"name": "Computer Science", "code": "CSE"},
                            "academic_years": {"name": "2026-27"},
                        },
                    },
                ])
            if name == "permission_workflow_steps":
                return FakeQuery([
                    {"permission_type_id": self.internship_type_id, "step_order": 1, "approver_role": "faculty"},
                    {"permission_type_id": self.internship_type_id, "step_order": 2, "approver_role": "hod"},
                    {"permission_type_id": self.internship_type_id, "step_order": 3, "approver_role": "principal"},
                    {"permission_type_id": self.od_type_id, "step_order": 1, "approver_role": "faculty"},
                    {"permission_type_id": self.od_type_id, "step_order": 2, "approver_role": "hod"},
                ])
            return FakeQuery([])

        mock_sb.table.side_effect = table_side_effect

        res = self.client.get("/api/v1/principal/requests?awaiting_my_action=true&status=pending")
        self.assertEqual(res.status_code, 200)
        body = res.json()
        self.assertEqual(len(body), 1)
        self.assertEqual(body[0]["id"], self.internship_req_id)
        self.assertTrue(body[0]["can_principal_act"])

    @patch("app.routers.principal.admin_supabase")
    def test_principal_decision_requires_rejection_reason(self, mock_sb):
        res = self.client.post(
            f"/api/v1/principal/requests/{self.internship_req_id}/decision",
            json={"decision": "rejected", "remarks": "  "},
        )
        self.assertEqual(res.status_code, 400)
        mock_sb.rpc.assert_not_called()

    @patch("app.routers.principal.admin_supabase")
    def test_principal_approval_calls_atomic_rpc_and_returns_pass(self, mock_sb):
        mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
            data={"status": "approved", "pass_code": "AB12CD34EF56", "qr_token": "tok"}
        )
        res = self.client.post(
            f"/api/v1/principal/requests/{self.internship_req_id}/decision",
            json={"decision": "approved", "remarks": "Approved for internship"},
        )
        self.assertEqual(res.status_code, 200)
        self.assertEqual(res.json()["status"], "approved")
        mock_sb.rpc.assert_called_once_with(
            "process_permission_approval",
            {
                "p_request_id": self.internship_req_id,
                "p_actor_id": self.principal_id,
                "p_decision": "approved",
                "p_remarks": "Approved for internship",
            },
        )

    @patch("app.routers.principal.admin_supabase")
    def test_principal_unauthorized_stage_returns_403(self, mock_sb):
        mock_sb.rpc.return_value.execute.side_effect = Exception(
            "You are not authorized for this approval stage"
        )
        res = self.client.post(
            f"/api/v1/principal/requests/{self.hod_req_id}/decision",
            json={"decision": "approved"},
        )
        self.assertEqual(res.status_code, 403)


if __name__ == "__main__":
    unittest.main()
