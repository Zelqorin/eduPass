from typing import Literal
from uuid import UUID

from pydantic import BaseModel, Field, SecretStr, field_validator


class CreateFacultyRequest(BaseModel):
    college_id: str | None = Field(
        default=None,
        min_length=2,
        max_length=50,
        pattern=r"^[A-Za-z0-9._-]+$",
    )
    full_name: str = Field(min_length=2, max_length=150)
    password: SecretStr
    role: Literal["faculty", "hod"]
    department_id: UUID
    employee_id: str = Field(min_length=2, max_length=50)
    designation: str | None = Field(default=None, max_length=100)

    @field_validator("college_id", mode="before")
    @classmethod
    def normalize_optional_college_id(cls, value: str | None) -> str | None:
        if isinstance(value, str):
            trimmed = value.strip()
            return trimmed if trimmed else None
        return value

    @field_validator("full_name", "employee_id", mode="before")
    @classmethod
    def trim_required_text(cls, value: str) -> str:
        if isinstance(value, str):
            return value.strip()
        return value

    @field_validator("designation", mode="before")
    @classmethod
    def normalize_designation(cls, value: str | None) -> str | None:
        if isinstance(value, str):
            trimmed = value.strip()
            return trimmed if trimmed else None
        return value


class BulkFacultyImportRequest(BaseModel):
    filename: str = Field(min_length=1, max_length=255)
    content_base64: str = Field(min_length=1, max_length=7_000_000)


class UpdateFacultyRequest(BaseModel):
    full_name: str = Field(min_length=2, max_length=150)
    employee_id: str | None = Field(default=None, min_length=2, max_length=50)
    designation: str | None = Field(default=None, max_length=100)
    is_active: bool
    department_id: UUID | None = None

    @field_validator("full_name", mode="before")
    @classmethod
    def trim_name(cls, value: str) -> str:
        if isinstance(value, str):
            return value.strip()
        return value

    @field_validator("employee_id", "designation", mode="before")
    @classmethod
    def normalize_optional_text(cls, value: str | None) -> str | None:
        if isinstance(value, str):
            trimmed = value.strip()
            return trimmed if trimmed else None
        return value


class FacultyDepartmentChangeRequest(BaseModel):
    department_id: UUID


class FacultyRoleChangeRequest(BaseModel):
    role: Literal["faculty", "hod"]


class FacultyStatusUpdate(BaseModel):
    is_active: bool
