
import re
from typing import Literal

from pydantic import BaseModel, Field, field_validator

CATEGORY_CODE_PATTERN = re.compile(r"^[A-Za-z0-9._-]+$")


class PermissionTypeCreate(BaseModel):
    code: str = Field(min_length=2, max_length=50)
    name: str = Field(min_length=2, max_length=100)
    description: str | None = Field(default=None, max_length=500)
    requires_document: bool = False
    is_active: bool = True

    @field_validator("code", mode="before")
    @classmethod
    def normalize_code(cls, value: str) -> str:
        if isinstance(value, str):
            return value.strip().upper().replace(" ", "_")
        return value

    @field_validator("code")
    @classmethod
    def validate_code_pattern(cls, value: str) -> str:
        if not CATEGORY_CODE_PATTERN.fullmatch(value):
            raise ValueError(
                "Category code may only contain letters, numbers, dots, underscores, and hyphens"
            )
        return value

    @field_validator("name", mode="before")
    @classmethod
    def trim_name(cls, value: str) -> str:
        if isinstance(value, str):
            return value.strip()
        return value

    @field_validator("description", mode="before")
    @classmethod
    def normalize_description(cls, value: str | None) -> str | None:
        if isinstance(value, str):
            trimmed = value.strip()
            return trimmed if trimmed else None
        return value


class PermissionTypeUpdate(PermissionTypeCreate):
    pass


class PermissionTypeStatusUpdate(BaseModel):
    is_active: bool


class WorkflowStep(BaseModel):
    step_order: int = Field(ge=1, le=3)
    approver_role: Literal["faculty", "hod", "principal"]


class WorkflowUpdate(BaseModel):
    steps: list[WorkflowStep] = Field(min_length=2, max_length=3)
