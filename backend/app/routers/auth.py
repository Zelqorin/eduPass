
from fastapi import APIRouter

from app.schemas.auth import LoginRequest, LoginResponse, RefreshRequest
from app.services.auth_service import login_user, refresh_user_session

router = APIRouter(prefix="/auth", tags=["Authentication"])


@router.post("/login", response_model=LoginResponse)
def login(request: LoginRequest):
    return login_user(
        college_id=request.college_id,
        password=request.password,
    )


@router.post("/refresh", response_model=LoginResponse)
def refresh(request: RefreshRequest):
    return refresh_user_session(
        refresh_token=request.refresh_token,
    )
