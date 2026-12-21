
from pydantic import BaseModel, Field
from uuid import UUID
from datetime import date


class DepartmentCreate(BaseModel):
    name: str = Field(min_length=2, max_length=100)
    code: str = Field(min_length=2, max_length=20)


class AcademicYearCreate(BaseModel):
    name: str
    start_date: date | None = None
    end_date: date | None = None


class SectionCreate(BaseModel):
    department_id: UUID
    academic_year_id: UUID
    name: str = Field(min_length=1, max_length=20)
