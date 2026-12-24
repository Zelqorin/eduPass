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


class AdminFacultyAssignmentTests(unittest.TestCase):
    def setUp(self):
        self.department_id = str(uuid4())
        self.academic_year_id = str(uuid4())
        self.section_id = str(uuid4())
        self.other_section_id = str(uuid4())
        self.assigned_faculty_id = str(uuid4())
        self.busy_faculty_id = str(uuid4())
        self.available_faculty_id = str(uuid4())
        self.assignment_id = str(uuid4())
        app.dependency_overrides[get_current_user] = lambda: {
            "id": str(uuid4()),
            "role": "admin",
            "must_change_password": False,
            "is_active": True,
        }
        self.client = TestClient(app)

    def tearDown(self):
        app.dependency_overrides.clear()

    def _profile(self, profile_id, full_name):
        return {
            "id": profile_id,
            "college_id": f"COL-{profile_id[:6]}",
            "full_name": full_name,
            "role": "faculty",
            "department_id": self.department_id,
            "is_active": True,
            "faculty_profiles": {
                "employee_id": f"EMP-{profile_id[:6]}",
                "designation": "Lecturer",
            },
            "departments": {"name": "Computer Science"},
        }

    @patch("app.routers.faculty.admin_supabase")
    def test_options_only_return_faculty_unassigned_in_department(
        self,
        mock_supabase,
    ):
        section_query = MagicMock()
        section_query.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data={
                "id": self.section_id,
                "department_id": self.department_id,
                "academic_year_id": self.academic_year_id,
            })
        )
        sections_query = MagicMock()
        sections_query.select.return_value.eq.return_value.eq.return_value.execute.return_value = (
            SimpleNamespace(data=[
                {"id": self.section_id},
                {"id": self.other_section_id},
            ])
        )
        assignments_query = MagicMock()
        assignments_query.select.return_value.in_.return_value.execute.return_value = (
            SimpleNamespace(data=[
                {
                    "id": self.assignment_id,
                    "faculty_id": self.assigned_faculty_id,
                    "section_id": self.section_id,
                },
                {
                    "id": str(uuid4()),
                    "faculty_id": self.busy_faculty_id,
                    "section_id": self.other_section_id,
                },
            ])
        )
        eligible_query = MagicMock()
        eligible_query.select.return_value.eq.return_value.eq.return_value.eq.return_value.order.return_value.execute.return_value = (
            SimpleNamespace(data=[
                self._profile(self.assigned_faculty_id, "Assigned Faculty"),
                self._profile(self.busy_faculty_id, "Busy Faculty"),
                self._profile(self.available_faculty_id, "Available Faculty"),
            ])
        )
        assigned_profiles_query = MagicMock()
        assigned_profiles_query.select.return_value.in_.return_value.execute.return_value = (
            SimpleNamespace(data=[
                self._profile(self.assigned_faculty_id, "Assigned Faculty"),
            ])
        )
        mock_supabase.table.side_effect = [
            section_query,
            sections_query,
            assignments_query,
            eligible_query,
            assigned_profiles_query,
        ]

        response = self.client.get(
            "/api/v1/faculty/assignment-options",
            params={
                "department_id": self.department_id,
                "academic_year_id": self.academic_year_id,
                "section_id": self.section_id,
            },
        )

        self.assertEqual(response.status_code, 200)
        body = response.json()
        self.assertEqual(
            [item["faculty_id"] for item in body["unassigned_faculty"]],
            [self.available_faculty_id],
        )
        self.assertEqual(
            body["assigned_faculty"][0]["assignment_id"],
            self.assignment_id,
        )
        self.assertEqual(
            body["assigned_faculty"][0]["faculty_id"],
            self.assigned_faculty_id,
        )

    @patch("app.routers.faculty.admin_supabase")
    def test_options_reject_a_section_outside_the_selected_department(
        self,
        mock_supabase,
    ):
        section_query = MagicMock()
        section_query.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data={
                "id": self.section_id,
                "department_id": str(uuid4()),
                "academic_year_id": self.academic_year_id,
            })
        )
        mock_supabase.table.return_value = section_query

        response = self.client.get(
            "/api/v1/faculty/assignment-options",
            params={
                "department_id": self.department_id,
                "academic_year_id": self.academic_year_id,
                "section_id": self.section_id,
            },
        )

        self.assertEqual(response.status_code, 400)
        mock_supabase.table.assert_called_once_with("sections")

    @patch("app.routers.faculty.admin_supabase")
    def test_options_reject_a_section_outside_the_selected_year(
        self,
        mock_supabase,
    ):
        section_query = MagicMock()
        section_query.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data={
                "id": self.section_id,
                "department_id": self.department_id,
                "academic_year_id": str(uuid4()),
            })
        )
        mock_supabase.table.return_value = section_query

        response = self.client.get(
            "/api/v1/faculty/assignment-options",
            params={
                "department_id": self.department_id,
                "academic_year_id": self.academic_year_id,
                "section_id": self.section_id,
            },
        )

        self.assertEqual(response.status_code, 400)
        mock_supabase.table.assert_called_once_with("sections")

    @patch("app.routers.faculty.admin_supabase")
    def test_admin_can_assign_an_unassigned_faculty_member(self, mock_supabase):
        section_query = MagicMock()
        section_query.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data={
                "id": self.section_id,
                "department_id": self.department_id,
                "academic_year_id": self.academic_year_id,
            })
        )
        faculty_query = MagicMock()
        faculty_query.select.return_value.eq.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data={
                "id": self.available_faculty_id,
                "role": "faculty",
                "department_id": self.department_id,
                "is_active": True,
                "faculty_profiles": {"profile_id": self.available_faculty_id},
            })
        )
        sections_query = MagicMock()
        sections_query.select.return_value.eq.return_value.eq.return_value.execute.return_value = (
            SimpleNamespace(data=[{"id": self.section_id}])
        )
        assignments_query = MagicMock()
        assignments_query.select.return_value.in_.return_value.execute.return_value = (
            SimpleNamespace(data=[])
        )
        insert_query = MagicMock()
        insert_query.insert.return_value.execute.return_value = SimpleNamespace(
            data=[{
                "id": self.assignment_id,
                "faculty_id": self.available_faculty_id,
                "section_id": self.section_id,
            }]
        )
        mock_supabase.table.side_effect = [
            section_query,
            faculty_query,
            sections_query,
            assignments_query,
            insert_query,
        ]

        response = self.client.post(
            "/api/v1/faculty/assign-section",
            json={
                "faculty_id": self.available_faculty_id,
                "academic_year_id": self.academic_year_id,
                "section_id": self.section_id,
            },
        )

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["data"][0]["id"], self.assignment_id)
        insert_query.insert.assert_called_once_with({
            "faculty_id": self.available_faculty_id,
            "section_id": self.section_id,
        })

    @patch("app.routers.faculty.admin_supabase")
    def test_assign_rejects_a_section_from_another_department(
        self,
        mock_supabase,
    ):
        section_query = MagicMock()
        section_query.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data={
                "id": self.section_id,
                "department_id": self.department_id,
                "academic_year_id": self.academic_year_id,
            })
        )
        faculty_query = MagicMock()
        faculty_query.select.return_value.eq.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data={
                "id": self.available_faculty_id,
                "role": "faculty",
                "department_id": str(uuid4()),
                "is_active": True,
            })
        )
        mock_supabase.table.side_effect = [section_query, faculty_query]

        response = self.client.post(
            "/api/v1/faculty/assign-section",
            json={
                "faculty_id": self.available_faculty_id,
                "academic_year_id": self.academic_year_id,
                "section_id": self.section_id,
            },
        )

        self.assertEqual(response.status_code, 400)
        self.assertEqual(mock_supabase.table.call_count, 2)

    @patch("app.routers.faculty.admin_supabase")
    def test_assign_rejects_a_section_that_already_has_a_faculty(
        self,
        mock_supabase,
    ):
        section_query = MagicMock()
        section_query.select.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data={
                "id": self.section_id,
                "department_id": self.department_id,
                "academic_year_id": self.academic_year_id,
            })
        )
        faculty_query = MagicMock()
        faculty_query.select.return_value.eq.return_value.eq.return_value.maybe_single.return_value.execute.return_value = (
            SimpleNamespace(data={
                "id": self.available_faculty_id,
                "role": "faculty",
                "department_id": self.department_id,
                "is_active": True,
            })
        )
        sections_query = MagicMock()
        sections_query.select.return_value.eq.return_value.eq.return_value.execute.return_value = (
            SimpleNamespace(data=[{"id": self.section_id}])
        )
        assignments_query = MagicMock()
        assignments_query.select.return_value.in_.return_value.execute.return_value = (
            SimpleNamespace(data=[{
                "id": self.assignment_id,
                "faculty_id": self.assigned_faculty_id,
                "section_id": self.section_id,
            }])
        )
        mock_supabase.table.side_effect = [
            section_query,
            faculty_query,
            sections_query,
            assignments_query,
        ]

        response = self.client.post(
            "/api/v1/faculty/assign-section",
            json={
                "faculty_id": self.available_faculty_id,
                "academic_year_id": self.academic_year_id,
                "section_id": self.section_id,
            },
        )

        self.assertEqual(response.status_code, 409)
        self.assertEqual(mock_supabase.table.call_count, 4)

    @patch("app.routers.faculty.admin_supabase")
    def test_admin_can_revoke_a_faculty_section_assignment(self, mock_supabase):
        query = MagicMock()
        query.delete.return_value.eq.return_value.select.return_value.execute.return_value = (
            SimpleNamespace(data=[{"id": self.assignment_id}])
        )
        mock_supabase.table.return_value = query

        response = self.client.delete(
            f"/api/v1/faculty/unassign-section/{self.assignment_id}"
        )

        self.assertEqual(response.status_code, 200)
        self.assertEqual(
            response.json(),
            {"message": "Faculty unassigned from section"},
        )
        query.delete.assert_called_once()

    @patch("app.routers.faculty.admin_supabase")
    def test_assignment_management_is_admin_only(self, mock_supabase):
        app.dependency_overrides[get_current_user] = lambda: {
            "id": str(uuid4()),
            "role": "hod",
            "must_change_password": False,
            "is_active": True,
        }

        response = self.client.get(
            "/api/v1/faculty/assignment-options",
            params={
                "department_id": self.department_id,
                "academic_year_id": self.academic_year_id,
                "section_id": self.section_id,
            },
        )

        self.assertEqual(response.status_code, 403)
        mock_supabase.table.assert_not_called()


if __name__ == "__main__":
    unittest.main()
