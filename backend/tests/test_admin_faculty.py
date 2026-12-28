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


class AdminFacultyTests(unittest.TestCase):
    def setUp(self):
        self.faculty_id = str(uuid4())
        self.department_id = str(uuid4())
        app.dependency_overrides[get_current_user] = lambda: {
            "id": str(uuid4()),
            "role": "admin",
            "must_change_password": False,
            "is_active": True,
        }
        self.client = TestClient(app)

    def tearDown(self):
        app.dependency_overrides.clear()

    def _faculty_profile(self):
        return {
            "id": self.faculty_id,
            "college_id": "FAC001",
            "full_name": "Mira Shah",
            "role": "faculty",
            "department_id": self.department_id,
            "is_active": True,
            "faculty_profiles": {
                "employee_id": "EMP001",
                "designation": "Lecturer",
            },
            "departments": {"name": "Computer Science"},
        }

    @patch("app.routers.admin.admin_supabase")
    def test_lists_faculty_by_department(self, mock_supabase):
        query = MagicMock()
        query.select.return_value.eq.return_value.eq.return_value.order.return_value.execute.return_value = (
            SimpleNamespace(data=[self._faculty_profile()])
        )
        sections_query = MagicMock()
        sections_query.select.return_value.in_.return_value.execute.return_value = (
            SimpleNamespace(data=[])
        )
        mock_supabase.table.side_effect = [query, sections_query]

        response = self.client.get(
            "/api/v1/admin/faculty",
            params={
                "department_id": self.department_id,
                "role": "faculty",
            },
        )

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json(), [{
            "faculty_id": self.faculty_id,
            "college_id": "FAC001",
            "full_name": "Mira Shah",
            "role": "faculty",
            "employee_id": "EMP001",
            "designation": "Lecturer",
            "is_active": True,
            "department_id": self.department_id,
            "department_name": "Computer Science",
            "assigned_sections": [],
        }])
        query.select.return_value.eq.assert_called_once_with(
            "department_id",
            self.department_id,
        )
        query.select.return_value.eq.return_value.eq.assert_called_once_with(
            "role",
            "faculty",
        )

    @patch("app.routers.admin.admin_supabase")
    def test_lists_hods_even_without_faculty_profile_records(self, mock_supabase):
        hod = {
            **self._faculty_profile(),
            "role": "hod",
            "faculty_profiles": None,
        }
        query = MagicMock()
        query.select.return_value.eq.return_value.eq.return_value.order.return_value.execute.return_value = (
            SimpleNamespace(data=[hod])
        )
        mock_supabase.table.return_value = query

        response = self.client.get(
            "/api/v1/admin/faculty",
            params={"department_id": self.department_id, "role": "hod"},
        )

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()[0]["role"], "hod")
        self.assertIsNone(response.json()[0]["employee_id"])
        self.assertIsNone(response.json()[0]["designation"])
        query.select.return_value.eq.return_value.eq.assert_called_once_with(
            "role",
            "hod",
        )

    @patch("app.routers.admin.admin_supabase")
    def test_admin_can_update_faculty_details(self, mock_supabase):
        updated_profile = {
            **self._faculty_profile(),
            "faculty_profiles": {
                "employee_id": "EMP101",
                "designation": "Senior Lecturer",
            },
        }
        current_read = MagicMock()
        current_read.select.return_value.eq.return_value.in_.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data=self._faculty_profile())
        )
        faculty_update = MagicMock()
        faculty_update.update.return_value.eq.return_value.eq.return_value.eq.return_value.select.return_value.execute.return_value = (
            SimpleNamespace(data=[{"profile_id": self.faculty_id}])
        )
        profile_update = MagicMock()
        profile_update.update.return_value.eq.return_value.eq.return_value.eq.return_value.eq.return_value.eq.return_value.select.return_value.execute.return_value = (
            SimpleNamespace(data=[{"id": self.faculty_id}])
        )
        reload_read = MagicMock()
        reload_read.select.return_value.eq.return_value.in_.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data=updated_profile)
        )
        sections_read = MagicMock()
        sections_read.select.return_value.in_.return_value.execute.return_value = (
            SimpleNamespace(data=[])
        )
        mock_supabase.table.side_effect = [
            current_read,
            faculty_update,
            profile_update,
            reload_read,
            sections_read,
        ]

        response = self.client.put(
            f"/api/v1/admin/faculty/{self.faculty_id}",
            json={
                "full_name": "Mira Shah",
                "employee_id": "EMP101",
                "designation": "Senior Lecturer",
                "is_active": True,
            },
        )

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["employee_id"], "EMP101")
        self.assertEqual(response.json()["designation"], "Senior Lecturer")
        faculty_update.update.assert_called_once_with({
            "employee_id": "EMP101",
            "designation": "Senior Lecturer",
        })
        profile_update.update.assert_called_once()

    @patch("app.routers.admin.admin_supabase")
    def test_admin_can_add_employee_details_while_updating_hod(self, mock_supabase):
        hod = {
            **self._faculty_profile(),
            "role": "hod",
            "faculty_profiles": None,
        }
        updated_hod = {
            **hod,
            "faculty_profiles": {
                "employee_id": "HOD101",
                "designation": "Head of Department",
            },
        }
        current_read = MagicMock()
        current_read.select.return_value.eq.return_value.in_.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data=hod)
        )
        faculty_insert = MagicMock()
        faculty_insert.insert.return_value.select.return_value.execute.return_value = (
            SimpleNamespace(data=[{"profile_id": self.faculty_id}])
        )
        profile_update = MagicMock()
        profile_update.update.return_value.eq.return_value.eq.return_value.eq.return_value.eq.return_value.eq.return_value.select.return_value.execute.return_value = (
            SimpleNamespace(data=[{"id": self.faculty_id}])
        )
        reload_read = MagicMock()
        reload_read.select.return_value.eq.return_value.in_.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data=updated_hod)
        )
        sections_read = MagicMock()
        sections_read.select.return_value.in_.return_value.execute.return_value = (
            SimpleNamespace(data=[])
        )
        mock_supabase.table.side_effect = [
            current_read,
            faculty_insert,
            profile_update,
            reload_read,
            sections_read,
        ]

        response = self.client.put(
            f"/api/v1/admin/faculty/{self.faculty_id}",
            json={
                "full_name": "Mira Shah",
                "employee_id": "HOD101",
                "designation": "Head of Department",
                "is_active": True,
            },
        )

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["role"], "hod")
        self.assertEqual(response.json()["employee_id"], "HOD101")
        faculty_insert.insert.assert_called_once_with({
            "profile_id": self.faculty_id,
            "employee_id": "HOD101",
            "designation": "Head of Department",
        })

    @patch("app.routers.admin.admin_supabase")
    def test_admin_can_update_hod_without_faculty_profile(self, mock_supabase):
        hod = {
            **self._faculty_profile(),
            "role": "hod",
            "faculty_profiles": None,
        }
        updated_hod = {**hod, "is_active": False}
        current_read = MagicMock()
        current_read.select.return_value.eq.return_value.in_.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data=hod)
        )
        profile_update = MagicMock()
        profile_update.update.return_value.eq.return_value.eq.return_value.eq.return_value.eq.return_value.eq.return_value.select.return_value.execute.return_value = (
            SimpleNamespace(data=[{"id": self.faculty_id}])
        )
        assignments_del = MagicMock()
        tokens_del = MagicMock()
        reload_read = MagicMock()
        reload_read.select.return_value.eq.return_value.in_.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data=updated_hod)
        )
        sections_read = MagicMock()
        sections_read.select.return_value.in_.return_value.execute.return_value = (
            SimpleNamespace(data=[])
        )
        mock_supabase.table.side_effect = [
            current_read,
            profile_update,
            assignments_del,
            tokens_del,
            reload_read,
            sections_read,
        ]

        response = self.client.put(
            f"/api/v1/admin/faculty/{self.faculty_id}",
            json={
                "full_name": "Mira Shah",
                "employee_id": None,
                "designation": None,
                "is_active": False,
            },
        )

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["role"], "hod")
        self.assertIsNone(response.json()["employee_id"])
        self.assertFalse(response.json()["is_active"])
        assignments_del.delete.return_value.eq.assert_called_once_with(
            "faculty_id", self.faculty_id
        )
        tokens_del.delete.return_value.eq.assert_called_once_with(
            "user_id", self.faculty_id
        )

    @patch("app.routers.admin.admin_supabase")
    def test_delete_deactivates_faculty_without_removing_records(
        self,
        mock_supabase,
    ):
        profile_update = MagicMock()
        profile_update.update.return_value.eq.return_value.in_.return_value.select.return_value.execute.return_value = (
            SimpleNamespace(data=[{"id": self.faculty_id}])
        )
        assignments_del = MagicMock()
        tokens_del = MagicMock()
        mock_supabase.table.side_effect = [
            profile_update,
            assignments_del,
            tokens_del,
        ]

        response = self.client.delete(
            f"/api/v1/admin/faculty/{self.faculty_id}"
        )

        self.assertEqual(response.status_code, 200)
        self.assertEqual(
            response.json(),
            {"message": "Staff account deactivated successfully"},
        )
        profile_update.update.assert_called_once()
        assignments_del.delete.return_value.eq.assert_called_once_with(
            "faculty_id", self.faculty_id
        )
        tokens_del.delete.return_value.eq.assert_called_once_with(
            "user_id", self.faculty_id
        )

    @patch("app.routers.admin.admin_supabase")
    def test_faculty_management_is_admin_only(self, mock_supabase):
        app.dependency_overrides[get_current_user] = lambda: {
            "id": str(uuid4()),
            "role": "principal",
            "must_change_password": False,
            "is_active": True,
        }

        response = self.client.get(
            "/api/v1/admin/faculty",
            params={
                "department_id": self.department_id,
                "role": "faculty",
            },
        )

        self.assertEqual(response.status_code, 403)
        mock_supabase.table.assert_not_called()

    @patch("app.routers.admin.admin_supabase")
    def test_faculty_listing_rejects_unknown_role_values(self, mock_supabase):
        response = self.client.get(
            "/api/v1/admin/faculty",
            params={
                "department_id": self.department_id,
                "role": "principal",
            },
        )

        self.assertEqual(response.status_code, 422)
        mock_supabase.table.assert_not_called()


if __name__ == "__main__":
    unittest.main()
