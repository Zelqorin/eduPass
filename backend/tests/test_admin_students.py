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
from postgrest.exceptions import APIError  # noqa: E402
from app.core.security import get_current_user  # noqa: E402
from app.main import app  # noqa: E402
from app.schemas.students import CreateStudentRequest  # noqa: E402
from app.services.user_service import create_student as create_student_service  # noqa: E402


class FakeQuery:
    def __init__(self, result):
        self.result = result
        self.filters = []

    def select(self, *args, **kwargs):
        return self

    def eq(self, *args, **kwargs):
        self.filters.append(args)
        return self

    def in_(self, *args, **kwargs):
        return self

    def order(self, *args, **kwargs):
        return self

    def maybe_single(self):
        if isinstance(self.result, list):
            self.result = self.result[0] if self.result else None
        return self

    def execute(self):
        return SimpleNamespace(data=self.result)


class AdminStudentTests(unittest.TestCase):
    def setUp(self):
        self.student_id = str(uuid4())
        self.department_id = str(uuid4())
        self.section_id = str(uuid4())
        self.academic_year_id = str(uuid4())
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
    def test_lists_students_by_department_and_section(self, mock_supabase):
        section_query = FakeQuery([{
                "id": self.section_id,
                "name": "A",
                "department_id": self.department_id,
                "academic_year_id": self.academic_year_id,
                "departments": {"name": "Computer Science"},
                "academic_years": {"name": "2026-27"},
            }])
        student_query = FakeQuery([{
                "profile_id": self.student_id,
                "roll_number": "26CSE001",
                "section_id": self.section_id,
                "semester": 1,
                "profiles": {
                    "college_id": "STU001",
                    "full_name": "Aarav Rao",
                    "is_active": True,
                },
            }])
        mock_supabase.table.side_effect = [section_query, student_query]

        response = self.client.get(
            "/api/v1/admin/students",
            params={
                "department_id": self.department_id,
                "academic_year_id": self.academic_year_id,
                "section_id": self.section_id,
            },
        )

        self.assertEqual(response.status_code, 200)
        self.assertIn(
            ("academic_year_id", self.academic_year_id),
            section_query.filters,
        )
        self.assertEqual(response.json(), [{
            "student_id": self.student_id,
            "college_id": "STU001",
            "full_name": "Aarav Rao",
            "is_active": True,
            "roll_number": "26CSE001",
            "section_id": self.section_id,
            "section_name": "A",
            "department_id": self.department_id,
            "department_name": "Computer Science",
            "academic_year_id": self.academic_year_id,
            "academic_year_name": "2026-27",
            "semester": 1,
        }])

    @patch("app.routers.admin.admin_supabase")
    def test_student_listing_allows_unfiltered_fetch(self, mock_supabase):
        mock_supabase.table.side_effect = [FakeQuery([])]
        response = self.client.get("/api/v1/admin/students")

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json(), [])

    @patch("app.routers.admin.provision_student")
    def test_admin_can_create_student_only_through_the_create_request(
        self,
        mock_create_student,
    ):
        mock_create_student.return_value = {
            "message": "Student created successfully",
            "student_id": self.student_id,
        }

        response = self.client.post(
            "/api/v1/admin/students",
            json={
                "college_id": "STU001",
                "full_name": "Aarav Rao",
                "password": "SecureTemporary123",
                "roll_number": "26CSE001",
                "section_id": self.section_id,
                "semester": 1,
            },
        )

        self.assertEqual(response.status_code, 201)
        self.assertEqual(response.json()["student_id"], self.student_id)
        request_data = mock_create_student.call_args.args[0]
        self.assertEqual(
            request_data.password.get_secret_value(),
            "SecureTemporary123",
        )
        self.assertNotIn("password", response.json())

    def test_student_creation_rejects_short_temporary_password(self):
        response = self.client.post(
            "/api/v1/admin/students",
            json={
                "college_id": "STU001",
                "full_name": "Aarav Rao",
                "password": "short",
                "roll_number": "26CSE001",
                "section_id": self.section_id,
                "semester": 1,
            },
        )

        self.assertEqual(response.status_code, 422)
        self.assertNotIn("short", response.text)

    @patch("app.services.user_service.admin_supabase")
    def test_student_provisioning_derives_department_and_forces_password_change(
        self,
        mock_supabase,
    ):
        section_query = MagicMock()
        section_query.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data={"department_id": self.department_id})
        )
        profile_query = MagicMock()
        profile_query.insert.return_value.execute.return_value = SimpleNamespace(
            data=[]
        )
        student_query = MagicMock()
        student_query.insert.return_value.execute.return_value = SimpleNamespace(
            data=[]
        )
        mock_supabase.table.side_effect = [
            section_query,
            profile_query,
            student_query,
        ]
        mock_supabase.auth.admin.create_user.return_value = SimpleNamespace(
            user=SimpleNamespace(id=self.student_id)
        )
        request_data = CreateStudentRequest(
            college_id="STU001",
            full_name="Aarav Rao",
            password="SecureTemporary123",
            roll_number="26CSE001",
            section_id=self.section_id,
            semester=1,
        )

        result = create_student_service(request_data)

        self.assertEqual(result["student_id"], self.student_id)
        mock_supabase.table.assert_any_call("profiles")
        profile_payload = profile_query.insert.call_args.args[0]
        self.assertEqual(profile_payload["role"], "student")
        self.assertEqual(profile_payload["department_id"], self.department_id)
        self.assertTrue(profile_payload["must_change_password"])
        self.assertNotIn("password", profile_payload)
        mock_supabase.auth.admin.create_user.assert_called_once()

    @patch("app.services.user_service.admin_supabase")
    def test_student_provisioning_rolls_back_auth_account_on_database_conflict(
        self,
        mock_supabase,
    ):
        from fastapi import HTTPException

        section_query = MagicMock()
        section_query.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data={"department_id": self.department_id})
        )
        profile_query = MagicMock()
        profile_query.insert.return_value.execute.return_value = SimpleNamespace(
            data=[]
        )
        student_query = MagicMock()
        student_query.insert.return_value.execute.side_effect = APIError({
            "code": "23505",
            "message": "duplicate roll number",
        })
        mock_supabase.table.side_effect = [
            section_query,
            profile_query,
            student_query,
        ]
        mock_supabase.auth.admin.create_user.return_value = SimpleNamespace(
            user=SimpleNamespace(id=self.student_id)
        )

        with self.assertRaises(HTTPException) as raised:
            create_student_service(CreateStudentRequest(
                college_id="STU001",
                full_name="Aarav Rao",
                password="SecureTemporary123",
                roll_number="26CSE001",
                section_id=self.section_id,
                semester=1,
            ))

        self.assertEqual(raised.exception.status_code, 409)
        mock_supabase.auth.admin.delete_user.assert_called_once_with(
            self.student_id
        )

    @patch("app.routers.admin.admin_supabase")
    def test_student_management_endpoints_are_admin_only(self, mock_supabase):
        app.dependency_overrides[get_current_user] = lambda: {
            "id": str(uuid4()),
            "role": "principal",
            "must_change_password": False,
            "is_active": True,
        }

        response = self.client.get(
            "/api/v1/admin/students",
            params={"department_id": self.department_id},
        )

        self.assertEqual(response.status_code, 403)
        mock_supabase.table.assert_not_called()

    @patch("app.routers.admin.admin_supabase")
    def test_updates_student_details(self, mock_supabase):
        updated_student = {
            "student_id": self.student_id,
            "college_id": "STU001",
            "full_name": "Aarav Kumar",
            "is_active": True,
            "roll_number": "26CSE101",
            "section_id": self.section_id,
            "section_name": "A",
            "department_id": self.department_id,
            "department_name": "Computer Science",
            "academic_year_id": self.academic_year_id,
            "academic_year_name": "2026-27",
            "semester": 2,
        }
        mock_supabase.rpc.return_value.execute.return_value = SimpleNamespace(
            data=updated_student
        )

        response = self.client.put(
            f"/api/v1/admin/students/{self.student_id}",
            json={
                "full_name": "Aarav Kumar",
                "roll_number": "26CSE101",
                "section_id": self.section_id,
                "semester": 2,
                "is_active": True,
            },
        )

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json(), updated_student)
        mock_supabase.rpc.assert_called_once_with(
            "update_student_details",
            {
                "p_student_id": self.student_id,
                "p_full_name": "Aarav Kumar",
                "p_roll_number": "26CSE101",
                "p_section_id": self.section_id,
                "p_semester": 2,
                "p_is_active": True,
            },
        )

    @patch("app.services.user_service.admin_supabase")
    @patch("app.routers.admin.admin_supabase")
    def test_update_works_when_the_database_migration_is_missing(
        self,
        mock_router_supabase,
        mock_service_supabase,
    ):
        expected = {
            "student_id": self.student_id,
            "college_id": "STU001",
            "full_name": "Aarav Rao",
            "is_active": True,
            "roll_number": "26CSE001",
            "section_id": self.section_id,
            "section_name": "A",
            "department_id": self.department_id,
            "department_name": "Computer Science",
            "academic_year_id": self.academic_year_id,
            "academic_year_name": "2026-27",
            "semester": 1,
        }
        mock_router_supabase.rpc.return_value.execute.side_effect = APIError({
            "code": "PGRST202",
            "message": "Function not found",
        })
        student_read = MagicMock()
        student_read.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data={
                "profile_id": self.student_id,
                "roll_number": "26CSE001",
                "section_id": self.section_id,
                "semester": 1,
                "profiles": {
                    "college_id": "STU001",
                    "full_name": "Aarav Rao",
                    "is_active": True,
                    "department_id": self.department_id,
                },
            })
        )
        section_read = MagicMock()
        section_read.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data={
                "id": self.section_id,
                "name": "A",
                "department_id": self.department_id,
                "academic_year_id": self.academic_year_id,
                "departments": {"name": "Computer Science"},
                "academic_years": {"name": "2026-27"},
            })
        )
        duplicate_read = MagicMock()
        duplicate_read.select.return_value.eq.return_value.neq.return_value.maybe_single.return_value.execute.return_value = (
            None
        )
        cr_read = MagicMock()
        cr_read.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
            None
        )
        student_update = MagicMock()
        student_update.update.return_value.eq.return_value.eq.return_value.eq.return_value.eq.return_value.select.return_value.execute.return_value = (
            SimpleNamespace(data=[{"profile_id": self.student_id}])
        )
        profile_update = MagicMock()
        profile_update.update.return_value.eq.return_value.eq.return_value.eq.return_value.eq.return_value.eq.return_value.select.return_value.execute.return_value = (
            SimpleNamespace(data=[{"id": self.student_id}])
        )
        mock_service_supabase.table.side_effect = [
            student_read,
            section_read,
            duplicate_read,
            cr_read,
            student_update,
            profile_update,
        ]

        response = self.client.put(
            f"/api/v1/admin/students/{self.student_id}",
            json={
                "full_name": "Aarav Rao",
                "roll_number": "26CSE001",
                "section_id": self.section_id,
                "semester": 1,
                "is_active": True,
            },
        )

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json(), expected)
        student_update.update.assert_called_once_with({
            "roll_number": "26CSE001",
            "section_id": self.section_id,
            "semester": 1,
        })
        profile_update.update.assert_called_once()

    @patch("app.services.user_service.admin_supabase")
    @patch("app.routers.admin.admin_supabase")
    def test_missing_student_in_fallback_returns_not_found(
        self,
        mock_router_supabase,
        mock_service_supabase,
    ):
        mock_router_supabase.rpc.return_value.execute.side_effect = APIError({
            "code": "PGRST202",
            "message": "Function not found",
        })
        student_read = MagicMock()
        student_read.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
            None
        )
        mock_service_supabase.table.return_value = student_read

        response = self.client.put(
            f"/api/v1/admin/students/{self.student_id}",
            json={
                "full_name": "Aarav Rao",
                "roll_number": "26CSE001",
                "section_id": self.section_id,
                "semester": 1,
                "is_active": True,
            },
        )

        self.assertEqual(response.status_code, 404)
        self.assertEqual(response.json()["detail"], "Student not found")

    @patch("app.routers.admin.admin_supabase")
    def test_delete_deactivates_student_without_removing_records(
        self,
        mock_supabase,
    ):
        student_query = MagicMock()
        student_query.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data={"profile_id": self.student_id})
        )
        profile_query = MagicMock()
        profile_query.update.return_value.eq.return_value.eq.return_value.select.return_value.execute.return_value = (
            SimpleNamespace(data=[{"id": self.student_id}])
        )
        cr_del = MagicMock()
        tokens_del = MagicMock()
        mock_supabase.table.side_effect = [
            student_query,
            profile_query,
            cr_del,
            tokens_del,
        ]

        response = self.client.delete(
            f"/api/v1/admin/students/{self.student_id}"
        )

        self.assertEqual(response.status_code, 200)
        self.assertEqual(
            response.json(),
            {"message": "Student deactivated successfully"},
        )
        update_payload = profile_query.update.call_args.args[0]
        self.assertFalse(update_payload["is_active"])
        self.assertIn("updated_at", update_payload)
        cr_del.delete.return_value.eq.assert_called_once_with(
            "student_id", self.student_id
        )
        tokens_del.delete.return_value.eq.assert_called_once_with(
            "user_id", self.student_id
        )


if __name__ == "__main__":
    unittest.main()
