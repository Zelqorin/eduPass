
from fastapi import APIRouter, Depends, HTTPException

from app.core.security import get_current_user
from app.core.config import settings
from app.core.supabase import admin_supabase
from app.schemas.password import ChangePasswordRequest
from supabase import create_client

router = APIRouter(prefix="/auth", tags=["Authentication"])


@router.post("/change-password")
def change_password(
    data: ChangePasswordRequest,
    user: dict = Depends(get_current_user),
):
    if data.current_password == data.new_password:
        raise HTTPException(400, "New password must be different")

    if data.new_password.strip() != data.new_password:
        raise HTTPException(400, "Password cannot start or end with spaces")

    email = f"{user['college_id'].strip().lower()}@users.edupass.invalid"

    try:
        auth_client = create_client(
            settings.SUPABASE_URL,
            settings.SUPABASE_ANON_KEY,
        )

        auth_client.auth.sign_in_with_password({
            "email": email,
            "password": data.current_password,
        })

        admin_supabase.auth.admin.update_user_by_id(
            user["id"],
            {"password": data.new_password},
        )

        admin_supabase.table("profiles").update({
            "must_change_password": False,
        }).eq("id", user["id"]).execute()

        return {"message": "Password changed successfully"}

    except Exception:
        raise HTTPException(400, "Password change failed")

