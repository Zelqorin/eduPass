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
        self._filters = {}

    def select(self, *args, **kwargs):
        return self

    def eq(self, col, val):
        self._filters[col] = val
        return self

    def in_(self, *args, **kwargs):
        return self

    def order(self, *args, **kwargs):
        return self

    def maybe_single(self):
        return self

    def execute(self):
        data = self._data
        if isinstance(data, list) and "status" in self._filters:
            data = [r for r in data if r.get("status") == self._filters["status"]]
        return SimpleNamespace(data=data)


class HodWorkflowTests(unittest.TestCase):
    def setUp(self):
        self.hod_id = str(uuid4())
        self.dept_id = str(uuid4())
        self.other_dept_id = str(uuid4())
        self.section_id = str(uuid4())
        self.type_id = str(uuid4())
        self.pending_hod_req_id = str(uuid4())
        self.pending_faculty_req_id = str(uuid4())
        self.approved_req_id = str(uuid4())
        self.rejected_req_id = str(uuid4())
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.hod_id,
            "college_id": "HOD-CSE-01",
            "full_name": "Dr. Kavita Nair",
            "role": "hod",
            "department_id": self.dept_id,
            "must_change_password": False,
            "is_active": True,
        }
        self.client = TestClient(app)

    def tearDown(self):
        app.dependency_overrides.clear()

    def _base_req(self, req_id, status, step_order, dept_id=None):
        now = datetime.now(timezone.utc)
        return {
            "id": req_id,
            "student_id": str(uuid4()),
            "section_id": self.section_id,
            "permission_type_id": self.type_id,
            "reason": "Technical workshop",
            "destination": "TechHub",
            "organization_name": "TechHub",
            "contact_number": "9876543210",
            "start_at": (now + timedelta(hours=1)).isoformat(),
            "end_at": (now + timedelta(hours=5)).isoformat(),
            "status": status,
            "current_step_order": step_order,
            "submitted_at": now.isoformat(),
            "created_at": now.isoformat(),
            "permission_types": {"code": "WORKSHOP", "name": "Workshop", "requires_document": False},
            "students": {"roll_number": "22CS01", "semester": 5, "profiles": {"full_name": "Arjun Kumar"}},
            "sections": {
                "name": "A",
                "department_id": dept_id or self.dept_id,
                "departments": {"name": "CSE"},
                "academic_years": {"name": "2026-27"},
            },
            "permission_documents": [],
        }

    def _workflow_steps(self):
        return [
            {"permission_type_id": self.type_id, "step_order": 1, "approver_role": "faculty"},
            {"permission_type_id": self.type_id, "step_order": 2, "approver_role": "hod"},
            {"permission_type_id": self.type_id, "step_order": 3, "approver_role": "principal"},
        ]

    @patch("app.routers.hod.admin_supabase")
    def test_hod_lists_department_requests_and_marks_can_hod_act(self, mock_sb):
        hod_approved_principal_pending_id = str(uuid4())
        hod_approved_principal_rejected_id = str(uuid4())
        faculty_rejected_id = str(uuid4())
        rows = [
            self._base_req(self.pending_hod_req_id, "pending", 2),
            self._base_req(self.pending_faculty_req_id, "pending", 1),
            self._base_req(hod_approved_principal_pending_id, "pending", 3),
            self._base_req(self.approved_req_id, "approved", 3),
            self._base_req(hod_approved_principal_rejected_id, "rejected", 3),
            self._base_req(self.rejected_req_id, "rejected", 2),
            self._base_req(faculty_rejected_id, "rejected", 1),
        ]
        now_iso = datetime.now(timezone.utc).isoformat()
        approvals = [
            # Faculty approved -> HOD pending
            {"request_id": self.pending_hod_req_id, "step_order": 1, "decision": "approved", "decided_at": now_iso},
            # HOD approved -> Principal pending
            {"request_id": hod_approved_principal_pending_id, "step_order": 1, "decision": "approved", "decided_at": now_iso},
            {"request_id": hod_approved_principal_pending_id, "step_order": 2, "decision": "approved", "decided_at": now_iso},
            # HOD approved -> Principal finally approved
            {"request_id": self.approved_req_id, "step_order": 1, "decision": "approved", "decided_at": now_iso},
            {"request_id": self.approved_req_id, "step_order": 2, "decision": "approved", "decided_at": now_iso},
            {"request_id": self.approved_req_id, "step_order": 3, "decision": "approved", "decided_at": now_iso},
            # HOD approved -> Principal rejected (remains in HOD approved history)
            {"request_id": hod_approved_principal_rejected_id, "step_order": 1, "decision": "approved", "decided_at": now_iso},
            {"request_id": hod_approved_principal_rejected_id, "step_order": 2, "decision": "approved", "decided_at": now_iso},
            {"request_id": hod_approved_principal_rejected_id, "step_order": 3, "decision": "rejected", "decided_at": now_iso},
            # HOD rejected
            {"request_id": self.rejected_req_id, "step_order": 1, "decision": "approved", "decided_at": now_iso},
            {"request_id": self.rejected_req_id, "step_order": 2, "decision": "rejected", "decided_at": now_iso},
            # Faculty rejected (not HOD rejected)
            {"request_id": faculty_rejected_id, "step_order": 1, "decision": "rejected", "decided_at": now_iso},
        ]

        def table_side_effect(name):
            if name == "sections":
                return FakeQuery([{"id": self.section_id}])
            if name == "permission_requests":
                return FakeQuery(rows)
            if name == "permission_workflow_steps":
                return FakeQuery(self._workflow_steps())
            if name == "permission_approvals":
                return FakeQuery(approvals)
            return FakeQuery([])

        mock_sb.table.side_effect = table_side_effect

        # All department requests
        res_all = self.client.get("/api/v1/hod/requests")
        self.assertEqual(res_all.status_code, 200)
        by_id = {r["id"]: r for r in res_all.json()}
        self.assertEqual(len(by_id), 7)
        self.assertTrue(by_id[self.pending_hod_req_id]["can_hod_act"])
        self.assertFalse(by_id[self.pending_hod_req_id]["can_faculty_act"])
        self.assertEqual(by_id[self.pending_hod_req_id]["hod_decision_status"], "pending")
        self.assertFalse(by_id[self.pending_faculty_req_id]["can_hod_act"])
        self.assertIsNone(by_id[self.pending_faculty_req_id]["hod_decision_status"])
        self.assertEqual(by_id[hod_approved_principal_pending_id]["hod_decision_status"], "approved")
        self.assertFalse(by_id[hod_approved_principal_pending_id]["can_hod_act"])
        self.assertEqual(by_id[self.approved_req_id]["hod_decision_status"], "approved")
        self.assertEqual(by_id[hod_approved_principal_rejected_id]["hod_decision_status"], "approved")
        self.assertEqual(by_id[self.rejected_req_id]["hod_decision_status"], "rejected")
        self.assertIsNone(by_id[faculty_rejected_id]["hod_decision_status"])

        # Awaiting HOD action only
        res_awaiting = self.client.get("/api/v1/hod/requests?awaiting_my_action=true")
        self.assertEqual(res_awaiting.status_code, 200)
        self.assertEqual([r["id"] for r in res_awaiting.json()], [self.pending_hod_req_id])

        # Status filters match HOD decision perspective
        res_pending = self.client.get("/api/v1/hod/requests?status=pending")
        self.assertEqual([r["id"] for r in res_pending.json()], [self.pending_hod_req_id])
        res_approved = self.client.get("/api/v1/hod/requests?status=approved")
        self.assertCountEqual(
            [r["id"] for r in res_approved.json()],
            [hod_approved_principal_pending_id, self.approved_req_id, hod_approved_principal_rejected_id],
        )
        res_rejected = self.client.get("/api/v1/hod/requests?status=rejected")
        self.assertEqual([r["id"] for r in res_rejected.json()], [self.rejected_req_id])

    @patch("app.routers.dashboard.admin_supabase")
    @patch("app.routers.hod.admin_supabase")
    def test_hod_dashboard_counts_match_request_list_filters(self, mock_hod_sb, mock_dash_sb):
        hod_approved_principal_pending_id = str(uuid4())
        hod_approved_principal_rejected_id = str(uuid4())
        faculty_rejected_id = str(uuid4())
        expired_id = str(uuid4())
        rows = [
            self._base_req(self.pending_hod_req_id, "pending", 2),
            self._base_req(self.pending_faculty_req_id, "pending", 1),
            self._base_req(hod_approved_principal_pending_id, "pending", 3),
            self._base_req(self.approved_req_id, "approved", 3),
            self._base_req(hod_approved_principal_rejected_id, "rejected", 3),
            self._base_req(self.rejected_req_id, "rejected", 2),
            self._base_req(faculty_rejected_id, "rejected", 1),
            self._base_req(expired_id, "expired", 2),
        ]
        now_iso = datetime.now(timezone.utc).isoformat()
        approvals = [
            {"request_id": hod_approved_principal_pending_id, "step_order": 2, "decision": "approved", "decided_at": now_iso},
            {"request_id": self.approved_req_id, "step_order": 2, "decision": "approved", "decided_at": now_iso},
            {"request_id": hod_approved_principal_rejected_id, "step_order": 2, "decision": "approved", "decided_at": now_iso},
            {"request_id": hod_approved_principal_rejected_id, "step_order": 3, "decision": "rejected", "decided_at": now_iso},
            {"request_id": self.rejected_req_id, "step_order": 2, "decision": "rejected", "decided_at": now_iso},
            {"request_id": faculty_rejected_id, "step_order": 1, "decision": "rejected", "decided_at": now_iso},
        ]

        def table_side_effect(name):
            if name == "departments":
                return FakeQuery({"name": "CSE"})
            if name == "sections":
                return FakeQuery([{"id": self.section_id}])
            if name == "permission_requests":
                return FakeQuery(rows)
            if name == "permission_workflow_steps":
                return FakeQuery(self._workflow_steps())
            if name == "permission_approvals":
                return FakeQuery(approvals)
            return FakeQuery([])

        mock_hod_sb.table.side_effect = table_side_effect
        mock_dash_sb.table.side_effect = table_side_effect

        dash = self.client.get("/api/v1/dashboard/hod")
        self.assertEqual(dash.status_code, 200)
        counts = dash.json()
        self.assertEqual(counts["department_sections"], 1)
        self.assertEqual(counts["pending_requests"], 1)
        self.assertEqual(counts["approved_requests"], 3)
        self.assertEqual(counts["rejected_requests"], 1)
        self.assertEqual(counts["department_name"], "CSE")

        self.assertEqual(len(self.client.get("/api/v1/hod/requests?status=pending").json()), counts["pending_requests"])
        self.assertEqual(len(self.client.get("/api/v1/hod/requests?status=approved").json()), counts["approved_requests"])
        self.assertEqual(len(self.client.get("/api/v1/hod/requests?status=rejected").json()), counts["rejected_requests"])
        self.assertEqual([r["id"] for r in self.client.get("/api/v1/hod/requests?status=expired").json()], [expired_id])

    @patch("app.routers.dashboard.admin_supabase")
    def test_hod_dashboard_without_department_returns_zeros(self, mock_dash_sb):
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.hod_id,
            "college_id": "HOD-NONE",
            "full_name": "Dr. Unassigned",
            "role": "hod",
            "department_id": None,
            "must_change_password": False,
            "is_active": True,
        }
        res = self.client.get("/api/v1/dashboard/hod")
        self.assertEqual(res.status_code, 200)
        self.assertEqual(res.json(), {
            "department_sections": 0,
            "pending_requests": 0,
            "approved_requests": 0,
            "rejected_requests": 0,
            "department_name": None,
        })
        mock_dash_sb.table.assert_not_called()

    @patch("app.routers.hod.admin_supabase")
    def test_hod_latest_decision_wins_in_list_and_detail(self, mock_sb):
        req = self._base_req(self.approved_req_id, "pending", 3)
        earlier = (datetime.now(timezone.utc) - timedelta(minutes=10)).isoformat()
        later = datetime.now(timezone.utc).isoformat()
        approvals = [
            {"request_id": self.approved_req_id, "step_order": 2, "decision": "rejected", "remarks": "Initial", "decided_at": earlier, "approver": {"full_name": "HOD", "role": "hod"}},
            {"request_id": self.approved_req_id, "step_order": 2, "decision": "approved", "remarks": "Updated", "decided_at": later, "approver": {"full_name": "HOD", "role": "hod"}},
        ]

        def list_side_effect(name):
            if name == "sections":
                return FakeQuery([{"id": self.section_id}])
            if name == "permission_requests":
                return FakeQuery([req])
            if name == "permission_workflow_steps":
                return FakeQuery(self._workflow_steps())
            if name == "permission_approvals":
                return FakeQuery(approvals)
            return FakeQuery([])

        mock_sb.table.side_effect = list_side_effect
        list_res = self.client.get("/api/v1/hod/requests?status=approved")
        self.assertEqual([r["id"] for r in list_res.json()], [self.approved_req_id])

        def detail_side_effect(name):
            if name == "permission_requests":
                return FakeQuery(req)
            if name == "permission_workflow_steps":
                return FakeQuery(self._workflow_steps())
            if name == "permission_approvals":
                return FakeQuery(approvals)
            return FakeQuery([])

        mock_sb.table.side_effect = detail_side_effect
        detail_res = self.client.get(f"/api/v1/hod/requests/{self.approved_req_id}")
        self.assertEqual(detail_res.status_code, 200)
        self.assertEqual(detail_res.json()["hod_decision_status"], "approved")

    @patch("app.routers.hod.admin_supabase")
    def test_hod_request_detail_blocks_other_department(self, mock_sb):
        other_req = self._base_req(self.pending_hod_req_id, "pending", 2, dept_id=self.other_dept_id)
        mock_sb.table.side_effect = lambda name: FakeQuery(other_req if name == "permission_requests" else [])

        res = self.client.get(f"/api/v1/hod/requests/{self.pending_hod_req_id}")
        self.assertEqual(res.status_code, 403)
        self.assertIn("outside your department", res.json()["detail"].lower())

    @patch("app.routers.hod.admin_supabase")
    def test_hod_request_detail_returns_approvals_and_can_hod_act(self, mock_sb):
        req = self._base_req(self.pending_hod_req_id, "pending", 2)
        approvals = [
            {
                "step_order": 1,
                "decision": "approved",
                "remarks": "Verified",
                "decided_at": datetime.now(timezone.utc).isoformat(),
                "approver": {"full_name": "Prof. Rao", "role": "faculty"},
            }
        ]

        def table_side_effect(name):
            if name == "permission_requests":
                return FakeQuery(req)
            if name == "permission_workflow_steps":
                return FakeQuery(self._workflow_steps())
            if name == "permission_approvals":
                return FakeQuery(approvals)
            return FakeQuery([])

        mock_sb.table.side_effect = table_side_effect

        res = self.client.get(f"/api/v1/hod/requests/{self.pending_hod_req_id}")
        self.assertEqual(res.status_code, 200)
        body = res.json()
        self.assertTrue(body["can_hod_act"])
        self.assertFalse(body["can_faculty_act"])
        self.assertEqual(body["hod_decision_status"], "pending")
        self.assertEqual(body["current_approver_role"], "hod")
        self.assertEqual(len(body["approvals"]), 1)
        self.assertEqual(body["approvals"][0]["approver_name"], "Prof. Rao")

    def test_faculty_cannot_access_hod_endpoints(self):
        app.dependency_overrides[get_current_user] = lambda: {
            "id": str(uuid4()),
            "college_id": "FAC-01",
            "full_name": "Prof. Faculty",
            "role": "faculty",
            "department_id": self.dept_id,
            "must_change_password": False,
            "is_active": True,
        }
        res = self.client.get("/api/v1/hod/requests")
        self.assertEqual(res.status_code, 403)

    @patch("app.routers.hod.notify_hod_approval")
    @patch("app.routers.hod.admin_supabase")
    def test_hod_approve_calls_rpc_and_notifies(self, mock_sb, mock_notify):
        def table_side_effect(name):
            if name == "permission_requests":
                return FakeQuery({
                    "id": self.pending_hod_req_id,
                    "student_id": str(uuid4()),
                    "section_id": self.section_id,
                    "sections": {"department_id": self.dept_id},
                })
            return FakeQuery([])

        mock_sb.table.side_effect = table_side_effect
        mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(
            data={"status": "pending", "next_approver": "principal"}
        )

        res = self.client.post(
            f"/api/v1/hod/requests/{self.pending_hod_req_id}/decision",
            json={"decision": "approved", "remarks": "Forwarded"},
        )
        self.assertEqual(res.status_code, 200)
        mock_sb.rpc.assert_called_once()
        mock_notify.assert_called_once()

    @patch("app.routers.hod.admin_supabase")
    def test_hod_reject_requires_reason(self, mock_sb):
        res = self.client.post(
            f"/api/v1/hod/requests/{self.pending_hod_req_id}/decision",
            json={"decision": "rejected", "remarks": "   "},
        )
        self.assertEqual(res.status_code, 400)


if __name__ == "__main__":
    unittest.main()
