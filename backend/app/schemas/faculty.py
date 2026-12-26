from pydantic import BaseModel, Field


class UpdateFacultyRequest(BaseModel):
    full_name: str = Field(min_length=2, max_length=150)
    employee_id: str | None = Field(default=None, min_length=2, max_length=50)
    designation: str | None = Field(default=None, max_length=100)
    is_active: bool
