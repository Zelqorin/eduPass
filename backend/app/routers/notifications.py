
from fastapi import APIRouter, Depends

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase

router = APIRouter(prefix="/notifications", tags=["Notifications"])


@router.get("/")
def get_notifications(
    user: dict = Depends(require_roles(
        "student", "faculty", "hod", "principal", "admin"
    )),
):
    return (
        admin_supabase.table("notifications")
        .select("*")
        .eq("user_id", user["id"])
        .order("created_at", desc=True)
        .execute()
    ).data


@router.patch("/read-all")
def mark_all_read(
    user: dict = Depends(require_roles(
        "student", "faculty", "hod", "principal", "admin"
    )),
):
    admin_supabase.table("notifications").update({
        "is_read": True
    }).eq("user_id", user["id"]).execute()

    return {"message": "Notifications marked as read"}
