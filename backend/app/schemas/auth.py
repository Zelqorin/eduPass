
from pydantic import BaseModel, Field


class LoginRequest(BaseModel):
    college_id: str = Field(min_length=1)
    password: str = Field(min_length=8)


class RefreshRequest(BaseModel):
    refresh_token: str = Field(min_length=1)


class LoginResponse(BaseModel):
    access_token: str
    refresh_token: str
    token_type: str = "bearer"
    must_change_password: bool
    expires_at: int | None = None
    expires_in: int | None = None
