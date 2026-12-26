
from pydantic import BaseModel, Field
from typing import Literal


class PermissionTypeCreate(BaseModel):
    code: str = Field(min_length=2, max_length=50)
    name: str = Field(min_length=2, max_length=100)
    description: str | None = None
    requires_document: bool = False


class WorkflowStep(BaseModel):
    step_order: int = Field(ge=1, le=10)
    approver_role: Literal["faculty", "hod", "principal"]


class WorkflowUpdate(BaseModel):
    steps: list[WorkflowStep] = Field(min_length=2, max_length=3)
