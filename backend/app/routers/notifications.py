
from fastapi import APIRouter, Depends, HTTPException, Query

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase

router = APIRouter(prefix="/notifications", tags=["Notifications"])


@router.get("/")
def get_notifications(
    user: dict = Depends(require_roles(
        "student", "faculty", "hod", "principal", "admin"
    )),
    page: int = Query(default=1, ge=1),
    page_size: int = Query(default=20, ge=1, le=100),
):
    query = (
        admin_supabase.table("notifications")
        .select("*")
        .eq("user_id", user["id"])
        .order("created_at", desc=True)
    )

    offset = (page - 1) * page_size
    query = query.range(offset, offset + page_size - 1)

    return query.execute().data


@router.delete("/")
def clear_all_notifications(
    user: dict = Depends(require_roles(
        "student", "faculty", "hod", "principal", "admin"
    )),
):
    """Permanently delete all notifications belonging to the authenticated user."""
    (
        admin_supabase.table("notifications")
        .delete()
        .eq("user_id", user["id"])
        .execute()
    )

    return {"message": "All notifications cleared"}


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


@router.patch("/{notification_id}/read")
def mark_notification_read(
    notification_id: str,
    user: dict = Depends(require_roles(
        "student", "faculty", "hod", "principal", "admin"
    )),
):
    """Mark a single notification as read.

    Only the authenticated user can mark their own notification as read.
    The user_id foreign key constraint ensures data isolation.
    """
    result = (
        admin_supabase.table("notifications")
        .update({"is_read": True})
        .eq("id", notification_id)
        .eq("user_id", user["id"])
        .execute()
    )

    if not result.data:
        raise HTTPException(
            status_code=404,
            detail="Notification not found or not owned by this user",
        )

    return {"message": "Notification marked as read"}
