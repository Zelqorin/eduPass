import base64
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

    def insert(self, payload):
        self._data = [payload] if isinstance(payload, dict) else payload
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


class StudentWorkflowTests(unittest.TestCase):
    def setUp(self):
        self.student_id = str(uuid4())
        self.type_id = str(uuid4())
        self.request_id = str(uuid4())
        app.dependency_overrides[get_current_user] = lambda: {
            "id": self.student_id,
            "college_id": "22CSE1047",
            "full_name": "Test Student",
            "role": "student",
            "department_id": str(uuid4()),
            "must_change_password": False,
            "is_active": True,
        }
        self.client = TestClient(app)

    def tearDown(self):
        app.dependency_overrides.clear()

    @patch("app.routers.student.admin_supabase")
    def test_list_permission_types_includes_workflow_steps(self, mock_sb):
        def table_side_effect(name):
            if name == "permission_types":
                return FakeQuery([
                    {
                        "id": self.type_id,
                        "code": "INTERNSHIP",
                        "name": "Internship",
                        "description": "Off-campus internship",
                        "requires_document": True,
                    }
                ])
            if name == "permission_workflow_steps":
                return FakeQuery([
                    {"permission_type_id": self.type_id, "step_order": 1, "approver_role": "faculty"},
                    {"permission_type_id": self.type_id, "step_order": 2, "approver_role": "hod"},
                    {"permission_type_id": self.type_id, "step_order": 3, "approver_role": "principal"},
                ])
            return FakeQuery([])

        mock_sb.table.side_effect = table_side_effect

        res = self.client.get("/api/v1/student/permission-types")
        self.assertEqual(res.status_code, 200)
        body = res.json()
        self.assertEqual(len(body), 1)
        self.assertEqual(body[0]["code"], "INTERNSHIP")
        self.assertEqual([s["approver_role"] for s in body[0]["workflow_steps"]], ["faculty", "hod", "principal"])

    @patch("app.routers.student.admin_supabase")
    def test_create_permission_validates_time_and_calls_rpc(self, mock_sb):
        mock_sb.rpc.return_value.execute.return_value = SimpleNamespace(data=self.request_id)
        start = datetime.now(timezone.utc) + timedelta(hours=1)
        end = start + timedelta(hours=3)

        res = self.client.post(
            "/api/v1/student/permissions",
            json={
                "permission_type_id": self.type_id,
                "reason": "Attending technical workshop",
                "destination": "TechHub",
                "organization_name": "TechHub",
                "contact_number": "9876543210",
                "start_at": start.isoformat(),
                "end_at": end.isoformat(),
            },
        )
        self.assertEqual(res.status_code, 200)
        self.assertEqual(res.json()["request_id"], self.request_id)
        mock_sb.rpc.assert_called_once()
        rpc_args = mock_sb.rpc.call_args[0][1]
        self.assertEqual(rpc_args["p_student_id"], self.student_id)

    @patch("app.routers.student.admin_supabase")
    def test_upload_document_uploads_to_storage_and_saves_metadata(self, mock_sb):
        storage_bucket = MagicMock()
        mock_sb.storage.list_buckets.return_value = [SimpleNamespace(name="permission-documents")]
        mock_sb.storage.from_.return_value = storage_bucket

        def table_side_effect(name):
            if name == "permission_requests":
                return FakeQuery({"id": self.request_id, "student_id": self.student_id})
            if name == "permission_documents":
                return FakeQuery([{"id": str(uuid4()), "file_name": "offer.pdf", "uploaded_at": "2026-12-21T10:00:00Z"}])
            return FakeQuery([])

        mock_sb.table.side_effect = table_side_effect

        payload = base64.b64encode(b"%PDF-1.4 test content").decode("ascii")
        res = self.client.post(
            f"/api/v1/student/permissions/{self.request_id}/documents",
            json={
                "file_name": "offer.pdf",
                "content_type": "application/pdf",
                "content_base64": payload,
            },
        )
        self.assertEqual(res.status_code, 200)
        storage_bucket.upload.assert_called_once()
        self.assertEqual(res.json()["file_name"], "offer.pdf")

    @patch("app.routers.student.admin_supabase")
    def test_my_permissions_search_and_limit(self, mock_sb):
        mock_sb.table.return_value = FakeQuery([
            {
                "id": "1",
                "reason": "Cloud workshop",
                "destination": "Hall A",
                "organization_name": "AWS",
                "permission_types": {"code": "WORKSHOP_SEMINAR", "name": "Workshop / Seminar"},
            },
            {
                "id": "2",
                "reason": "Internship orientation",
                "destination": "Nexora",
                "organization_name": "Nexora Labs",
                "permission_types": {"code": "INTERNSHIP", "name": "Internship"},
            },
        ])
        res = self.client.get("/api/v1/student/permissions?search=nexora&limit=1")
        self.assertEqual(res.status_code, 200)
        self.assertEqual(len(res.json()), 1)
        self.assertEqual(res.json()[0]["id"], "2")

    @patch("app.routers.student_passes.admin_supabase")
    def test_active_passes_filters_expired_and_revoked(self, mock_sb):
        now = datetime.now(timezone.utc)
        valid_req_id = str(uuid4())
        expired_req_id = str(uuid4())

        def table_side_effect(name):
            if name == "permission_requests":
                return FakeQuery([
                    {
                        "id": valid_req_id,
                        "status": "approved",
                        "reason": "Workshop",
                        "destination": "Auditorium",
                        "organization_name": "TechHub",
                        "start_at": (now - timedelta(hours=1)).isoformat(),
                        "end_at": (now + timedelta(hours=2)).isoformat(),
                        "permission_type_id": self.type_id,
                        "permission_types": {"code": "WORKSHOP_SEMINAR", "name": "Workshop / Seminar"},
                    },
                    {
                        "id": expired_req_id,
                        "status": "approved",
                        "reason": "Old pass",
                        "destination": "Hall B",
                        "organization_name": "OldOrg",
                        "start_at": (now - timedelta(days=2)).isoformat(),
                        "end_at": (now - timedelta(days=1)).isoformat(),
                        "permission_type_id": self.type_id,
                        "permission_types": {"code": "OD", "name": "On-Duty (OD)"},
                    },
                ])
            if name == "digital_passes":
                q = MagicMock()
                def eq_side_effect(col, val):
                    if val == valid_req_id:
                        return FakeQuery({
                            "pass_code": "PASS123",
                            "valid_from": (now - timedelta(hours=1)).isoformat(),
                            "valid_until": (now + timedelta(hours=2)).isoformat(),
                            "is_revoked": False,
                        })
                    return FakeQuery({
                        "pass_code": "EXPIRED1",
                        "valid_from": (now - timedelta(days=2)).isoformat(),
                        "valid_until": (now - timedelta(days=1)).isoformat(),
                        "is_revoked": False,
                    })
                q.select.return_value.eq.side_effect = eq_side_effect
                return q
            if name == "permission_approvals":
                return FakeQuery([
                    {
                        "step_order": 1,
                        "decision": "approved",
                        "decided_at": now.isoformat(),
                        "approver": {"full_name": "Dr. Rao", "role": "faculty"},
                    }
                ])
            return FakeQuery([])

        mock_sb.table.side_effect = table_side_effect

        res = self.client.get("/api/v1/student/passes/active")
        self.assertEqual(res.status_code, 200)
        passes = res.json()
        self.assertEqual(len(passes), 1)
        self.assertEqual(passes[0]["pass_code"], "PASS123")
        self.assertEqual(passes[0]["approvals"][0]["approver_name"], "Dr. Rao")


if __name__ == "__main__":
    unittest.main()
