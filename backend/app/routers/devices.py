
import logging

from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field

from app.core.permissions import require_roles
from app.core.security import get_current_user
from app.core.supabase import admin_supabase

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/devices", tags=["Device Management"])


class DeviceTokenRequest(BaseModel):
    fcm_token: str = Field(min_length=20)
    device_type: str = "android"


class DeviceTokenUnregisterRequest(BaseModel):
    fcm_token: str = Field(min_length=20)


class DeviceTokenResponse(BaseModel):
    message: str


@router.post("/register")
def register_device(
    data: DeviceTokenRequest,
    user: dict = Depends(require_roles(
        "student", "faculty", "hod", "principal", "admin"
    )),
):
    if data.device_type not in ("android", "web"):
        raise HTTPException(400, "Invalid device type")

    try:
        existing_response = (
            admin_supabase.table("device_tokens")
            .select("id")
            .eq("fcm_token", data.fcm_token)
            .maybe_single()
            .execute()
        )

        # Handle None response object or None .data (no existing token).
        # Both mean "no existing token" and we should proceed to insert.
        existing = None
        if existing_response is not None:
            existing = getattr(existing_response, "data", None)

        if existing:
            result = (
                admin_supabase.table("device_tokens")
                .update({
                    "user_id": user["id"],
                    "device_type": data.device_type,
                })
                .eq("id", existing["id"])
                .execute()
            )
        else:
            result = (
                admin_supabase.table("device_tokens")
                .insert({
                    "user_id": user["id"],
                    "fcm_token": data.fcm_token,
                    "device_type": data.device_type,
                })
                .execute()
            )

        return {"message": "Device registered successfully"}

    except Exception:
        logger.exception(
            "Device registration failed for user %s", user.get("id")
        )
        raise HTTPException(500, "Device registration failed")


@router.delete("/unregister")
def unregister_device(
    data: DeviceTokenUnregisterRequest,
    user: dict = Depends(get_current_user),
):
    """Unregister an FCM device token belonging to the authenticated user.

    Only the authenticated user's own token can be deleted. The deletion is
    scoped by both ``fcm_token`` and ``user_id`` so one user cannot remove
    another user's device registration.

    Idempotent: returns success even if the token is already absent.
    """
    try:
        result = (
            admin_supabase.table("device_tokens")
            .delete()
            .eq("fcm_token", data.fcm_token)
            .eq("user_id", user["id"])
            .execute()
        )

        return {"message": "Device unregistered successfully"}

    except Exception:
        raise HTTPException(500, "Device unregistration failed")
