
from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase

router = APIRouter(prefix="/devices", tags=["Device Management"])


class DeviceTokenRequest(BaseModel):
    fcm_token: str = Field(min_length=20)
    device_type: str = "android"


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
        existing = (
            admin_supabase.table("device_tokens")
            .select("id")
            .eq("fcm_token", data.fcm_token)
            .maybe_single()
            .execute()
        ).data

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
        raise HTTPException(500, "Device registration failed")
