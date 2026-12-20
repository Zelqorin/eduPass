
from fastapi import APIRouter, Depends

from app.core.security import get_current_user
from app.core.permissions import require_roles

router = APIRouter(prefix="/users", tags=["Users"])


@router.get("/me")
def get_my_profile(user: dict = Depends(get_current_user)):
    return user


@router.get("/student-only")
def student_only(
    user: dict = Depends(require_roles("student")),
):
    return {"message": "Student access granted"}
