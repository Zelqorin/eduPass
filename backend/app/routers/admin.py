
from fastapi import APIRouter, Depends

from app.core.permissions import require_roles
from app.schemas.users import CreateUserRequest
from app.services.user_service import create_user

router = APIRouter(prefix="/admin", tags=["Admin"])


@router.post("/users")
def provision_user(
    data: CreateUserRequest,
    admin: dict = Depends(require_roles("admin")),
):
    return create_user(data)
