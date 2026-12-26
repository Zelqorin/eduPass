
from pydantic import BaseModel, Field


class LoginRequest(BaseModel):
    college_id: str = Field(min_length=1)
    password: str = Field(min_length=8)


class LoginResponse(BaseModel):
    access_token: str
    refresh_token: str
    token_type: str = "bearer"
    must_change_password: bool
