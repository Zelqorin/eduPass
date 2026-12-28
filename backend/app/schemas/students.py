from uuid import UUID

from pydantic import BaseModel, Field, SecretStr, field_validator


class UpdateStudentRequest(BaseModel):
    full_name: str = Field(min_length=2, max_length=150)
    roll_number: str = Field(min_length=2, max_length=50)
    section_id: UUID
    semester: int | None = Field(default=None, ge=1, le=8)
    is_active: bool

    @field_validator("full_name", "roll_number", mode="before")
    @classmethod
    def trim_required_text(cls, value: str) -> str:
        if isinstance(value, str):
            return value.strip()
        return value


class CreateStudentRequest(BaseModel):
    college_id: str = Field(
        min_length=2,
        max_length=50,
        pattern=r"^[A-Za-z0-9._-]+$",
    )
    full_name: str = Field(min_length=2, max_length=150)
    password: SecretStr
    roll_number: str = Field(min_length=2, max_length=50)
    section_id: UUID
    semester: int | None = Field(default=None, ge=1, le=8)

    @field_validator("college_id", "full_name", "roll_number", mode="before")
    @classmethod
    def trim_required_text(cls, value: str) -> str:
        if isinstance(value, str):
            return value.strip()
        return value


class StudentStatusUpdate(BaseModel):
    is_active: bool


class StudentSectionChangeRequest(BaseModel):
    section_id: UUID
    semester: int | None = Field(default=None, ge=1, le=8)
