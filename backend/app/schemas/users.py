
from pydantic import BaseModel, Field
from typing import Literal
from uuid import UUID


class CreateUserRequest(BaseModel):
    college_id: str = Field(min_length=2, max_length=50)
    full_name: str = Field(min_length=2, max_length=150)
    password: str = Field(min_length=8)
    role: Literal["student", "faculty", "hod", "principal", "admin"]
    department_id: UUID | None = None
    section_id: UUID | None = None
    semester: int | None = Field(default=None, ge=1, le=8)
    employee_id: str | None = None
    designation: str | None = None
