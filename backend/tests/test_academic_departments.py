import sys
import unittest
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
from postgrest.exceptions import APIError  # noqa: E402


class FakeDepartmentQuery:
    def __init__(self, result=None, execute_error=None):
        self.result = result
        self.execute_error = execute_error
        self.single = False

    def select(self, *args, **kwargs):
        return self

    def insert(self, *args, **kwargs):
        return self

    def update(self, *args, **kwargs):
        return self

    def delete(self, *args, **kwargs):
        return self

    def eq(self, *args, **kwargs):
        return self

    def in_(self, *args, **kwargs):
        return self

    def order(self, *args, **kwargs):
        return self

    def maybe_single(self):
        self.single = True
        return self

    def execute(self):
        if self.execute_error:
            raise self.execute_error
        if self.single:
            return SimpleNamespace(
                data=self.result[0] if self.result else None
            )
        return SimpleNamespace(data=self.result)


class AcademicDepartmentTests(unittest.TestCase):
    def setUp(self):
        app.dependency_overrides[get_current_user] = lambda: {
            "id": str(uuid4()),
            "role": "admin",
            "must_change_password": False,
            "is_active": True,
        }
        self.client = TestClient(app)
        self.department_id = str(uuid4())

    def tearDown(self):
        app.dependency_overrides.clear()

    @patch("app.routers.academic.admin_supabase")
    def test_admin_can_list_create_and_retrieve_departments(self, mock_supabase):
        department = {
            "id": self.department_id,
            "name": "Computer Science",
            "code": "CSE",
        }
        enriched_department = {
            **department,
            "is_active": True,
            "hod_id": None,
            "hod_name": None,
            "hod_college_id": None,
            "student_count": 0,
            "faculty_count": 0,
        }
        mock_supabase.table.side_effect = lambda table: (
            FakeDepartmentQuery([department])
            if table == "departments"
            else FakeDepartmentQuery([])
        )

        response = self.client.get("/api/v1/admin/academic/departments")
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json(), [enriched_department])

        response = self.client.get(
            f"/api/v1/admin/academic/departments/{self.department_id}"
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json(), enriched_department)

        response = self.client.post(
            "/api/v1/admin/academic/departments",
            json={"name": "Computer Science", "code": "cse"},
        )
        self.assertEqual(response.status_code, 201)
        self.assertEqual(response.json(), enriched_department)

    @patch("app.routers.academic.admin_supabase")
    def test_admin_can_update_and_delete_department(self, mock_supabase):
        department = {
            "id": self.department_id,
            "name": "Computing",
            "code": "CS",
        }
        enriched_department = {
            **department,
            "is_active": True,
            "hod_id": None,
            "hod_name": None,
            "hod_college_id": None,
            "student_count": 0,
            "faculty_count": 0,
        }
        mock_supabase.table.side_effect = lambda table: (
            FakeDepartmentQuery([department])
            if table == "departments"
            else FakeDepartmentQuery([])
        )

        response = self.client.put(
            f"/api/v1/admin/academic/departments/{self.department_id}",
            json={"name": "Computing", "code": "cs"},
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json(), enriched_department)

        response = self.client.delete(
            f"/api/v1/admin/academic/departments/{self.department_id}"
        )
        self.assertEqual(response.status_code, 204)

    @patch("app.routers.academic.admin_supabase")
    def test_delete_rejects_departments_referenced_by_existing_records(
        self,
        mock_supabase,
    ):
        mock_supabase.table.return_value = FakeDepartmentQuery(
            execute_error=APIError({
                "code": "23503",
                "message": "Foreign key violation",
            })
        )

        response = self.client.delete(
            f"/api/v1/admin/academic/departments/{self.department_id}"
        )
        self.assertEqual(response.status_code, 409)
        self.assertEqual(
            response.json()["detail"],
            "Department is in use and cannot be deleted",
        )

    def test_department_endpoints_are_admin_only(self):
        app.dependency_overrides[get_current_user] = lambda: {
            "id": str(uuid4()),
            "role": "faculty",
            "must_change_password": False,
            "is_active": True,
        }

        response = self.client.get("/api/v1/admin/academic/departments")
        self.assertEqual(response.status_code, 403)

    @patch("app.routers.academic.admin_supabase")
    def test_admin_can_list_academic_years(self, mock_supabase):
        academic_year = {
            "id": str(uuid4()),
            "name": "2026-27",
            "start_date": "2026-07-01",
            "end_date": "2027-06-30",
            "is_active": True,
            "created_at": "2026-01-01T00:00:00Z",
        }
        mock_supabase.table.side_effect = lambda table: (
            FakeDepartmentQuery([academic_year])
            if table == "academic_years"
            else FakeDepartmentQuery([])
        )

        response = self.client.get("/api/v1/admin/academic/academic-years")

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json(), [{**academic_year, "section_count": 0}])
        mock_supabase.table.assert_any_call("academic_years")

    @patch("app.routers.academic.admin_supabase")
    def test_admin_can_create_academic_year_without_sections(self, mock_supabase):
        academic_year = {
            "id": str(uuid4()),
            "name": "2026-27",
            "start_date": "2026-07-01",
            "end_date": "2027-06-30",
            "is_active": True,
            "created_at": "2026-01-01T00:00:00Z",
        }
        mock_supabase.table.side_effect = lambda table: (
            FakeDepartmentQuery([academic_year])
            if table == "academic_years"
            else FakeDepartmentQuery([])
        )

        response = self.client.post(
            "/api/v1/admin/academic/academic-years",
            json={
                "name": "2026-27",
                "start_date": "2026-07-01",
                "end_date": "2027-06-30",
                "is_active": True,
            },
        )

        self.assertEqual(response.status_code, 201)
        self.assertEqual(response.json(), {**academic_year, "section_count": 0})

    @patch("app.routers.academic.admin_supabase")
    def test_admin_can_create_academic_year_with_sections(self, mock_supabase):
        year_id = str(uuid4())
        academic_year = {
            "id": year_id,
            "name": "1st Year",
            "start_date": None,
            "end_date": None,
            "is_active": True,
            "created_at": "2026-01-01T00:00:00Z",
        }
        inserted_sections_payload = []

        class RecordingQuery(FakeDepartmentQuery):
            def __init__(self, table, result=None, execute_error=None):
                super().__init__(result=result, execute_error=execute_error)
                self.table_name = table

            def insert(self, payload):
                if self.table_name == "sections":
                    inserted_sections_payload.extend(payload)
                return self

        def table_side_effect(table):
            if table == "departments":
                return RecordingQuery(table, [{"id": self.department_id}])
            if table == "academic_years":
                return RecordingQuery(table, [academic_year])
            if table == "sections":
                return RecordingQuery(
                    table,
                    [
                        {
                            "id": str(uuid4()),
                            "department_id": self.department_id,
                            "academic_year_id": year_id,
                            "name": "A",
                        },
                        {
                            "id": str(uuid4()),
                            "department_id": self.department_id,
                            "academic_year_id": year_id,
                            "name": "B",
                        },
                    ],
                )
            return RecordingQuery(table, [])

        mock_supabase.table.side_effect = table_side_effect

        response = self.client.post(
            "/api/v1/admin/academic/academic-years",
            json={
                "name": "1st Year",
                "is_active": True,
                "sections": [
                    {"department_id": self.department_id, "name": " a "},
                    {"department_id": self.department_id, "name": "b"},
                ],
            },
        )

        self.assertEqual(response.status_code, 201)
        self.assertEqual(response.json()["section_count"], 2)
        self.assertEqual(
            inserted_sections_payload,
            [
                {
                    "department_id": self.department_id,
                    "academic_year_id": year_id,
                    "name": "A",
                },
                {
                    "department_id": self.department_id,
                    "academic_year_id": year_id,
                    "name": "B",
                },
            ],
        )

    def test_create_academic_year_rejects_duplicate_sections(self):
        response = self.client.post(
            "/api/v1/admin/academic/academic-years",
            json={
                "name": "1st Year",
                "sections": [
                    {"department_id": self.department_id, "name": "a"},
                    {"department_id": self.department_id, "name": "A"},
                ],
            },
        )

        self.assertEqual(response.status_code, 422)

    @patch("app.routers.academic.admin_supabase")
    def test_create_academic_year_rejects_missing_department(self, mock_supabase):
        missing_dept_id = str(uuid4())
        calls = []

        def table_side_effect(table):
            calls.append(table)
            return FakeDepartmentQuery([])

        mock_supabase.table.side_effect = table_side_effect

        response = self.client.post(
            "/api/v1/admin/academic/academic-years",
            json={
                "name": "2nd Year",
                "sections": [{"department_id": missing_dept_id, "name": "A"}],
            },
        )

        self.assertEqual(response.status_code, 404)
        self.assertEqual(calls, ["departments"])

    @patch("app.routers.academic.admin_supabase")
    def test_create_academic_year_rolls_back_when_section_insert_fails(
        self,
        mock_supabase,
    ):
        year_id = str(uuid4())
        academic_year = {
            "id": year_id,
            "name": "3rd Year",
            "start_date": None,
            "end_date": None,
            "is_active": True,
            "created_at": "2026-01-01T00:00:00Z",
        }
        year_deleted = False

        class TrackingYearQuery(FakeDepartmentQuery):
            def delete(self):
                nonlocal year_deleted
                year_deleted = True
                return self

        def table_side_effect(table):
            if table == "departments":
                return FakeDepartmentQuery([{"id": self.department_id}])
            if table == "academic_years":
                return TrackingYearQuery([academic_year])
            if table == "sections":
                return FakeDepartmentQuery(
                    execute_error=APIError({
                        "code": "23505",
                        "message": "Duplicate section",
                    })
                )
            return FakeDepartmentQuery([])

        mock_supabase.table.side_effect = table_side_effect

        response = self.client.post(
            "/api/v1/admin/academic/academic-years",
            json={
                "name": "3rd Year",
                "sections": [{"department_id": self.department_id, "name": "A"}],
            },
        )

        self.assertEqual(response.status_code, 409)
        self.assertTrue(year_deleted)


if __name__ == "__main__":
    unittest.main()
