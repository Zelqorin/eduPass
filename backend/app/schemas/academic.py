
from datetime import date
import re
from uuid import UUID

from pydantic import BaseModel, Field, field_validator

DEPARTMENT_CODE_PATTERN = re.compile(r"^[A-Za-z0-9._-]+$")


class DepartmentCreate(BaseModel):
    name: str = Field(min_length=2, max_length=100)
    code: str = Field(min_length=2, max_length=20)

    @field_validator("name", mode="before")
    @classmethod
    def strip_name(cls, value: str) -> str:
        if isinstance(value, str):
            return value.strip()
        return value

    @field_validator("code", mode="before")
    @classmethod
    def normalize_code(cls, value: str) -> str:
        if isinstance(value, str):
            return value.strip().upper()
        return value

    @field_validator("code")
    @classmethod
    def validate_code_pattern(cls, value: str) -> str:
        if not DEPARTMENT_CODE_PATTERN.fullmatch(value):
            raise ValueError(
                "Department code may only contain letters, numbers, dots, underscores, and hyphens"
            )
        return value


class DepartmentUpdate(DepartmentCreate):
    is_active: bool | None = None


class DepartmentStatusUpdate(BaseModel):
    is_active: bool


class DepartmentAssignHodRequest(BaseModel):
    hod_id: UUID | None = None


class AcademicYearCreate(BaseModel):
    name: str = Field(min_length=2, max_length=50)
    start_date: date | None = None
    end_date: date | None = None
    is_active: bool = True

    @field_validator("name", mode="before")
    @classmethod
    def strip_year_name(cls, value: str) -> str:
        if isinstance(value, str):
            return value.strip()
        return value

    @field_validator("end_date")
    @classmethod
    def validate_date_order(cls, end_date: date | None, info) -> date | None:
        start_date = info.data.get("start_date")
        if start_date is not None and end_date is not None and end_date < start_date:
            raise ValueError("End date must be on or after start date")
        return end_date


class AcademicYearUpdate(AcademicYearCreate):
    pass


class AcademicYearStatusUpdate(BaseModel):
    is_active: bool


class SectionCreate(BaseModel):
    department_id: UUID
    academic_year_id: UUID
    name: str = Field(min_length=1, max_length=20)

    @field_validator("name", mode="before")
    @classmethod
    def normalize_section_name(cls, value: str) -> str:
        if isinstance(value, str):
            return value.strip().upper()
        return value


class SectionUpdate(SectionCreate):
    pass
