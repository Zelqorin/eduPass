import hashlib
from datetime import datetime, timezone

from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase

router = APIRouter(prefix="/passes", tags=["Digital Passes"])


class VerifyPassRequest(BaseModel):
    qr_token: str
    action: str


@router.post("/verify")
def verify_pass(
    data: VerifyPassRequest,
    user: dict = Depends(require_roles("faculty", "hod", "principal")),
):
    if data.action not in ("exit", "entry"):
        raise HTTPException(400, "Invalid scan action")

    token_hash = hashlib.sha256(data.qr_token.encode()).hexdigest()

    result = (
        admin_supabase.table("digital_passes")
        .select(
            "id, request_id, pass_code, valid_from, valid_until, "
            "is_revoked, exit_scanned_at, entry_scanned_at"
        )
        .eq("qr_token_hash", token_hash)
        .maybe_single()
        .execute()
    )

    if not result.data:
        raise HTTPException(404, "Invalid pass")

    pass_data = result.data

    if pass_data["is_revoked"]:
        raise HTTPException(403, "Pass has been revoked")

    now = datetime.now(timezone.utc)

    valid_from = datetime.fromisoformat(
        pass_data["valid_from"].replace("Z", "+00:00")
    )
    valid_until = datetime.fromisoformat(
        pass_data["valid_until"].replace("Z", "+00:00")
    )

    if not valid_from <= now <= valid_until:
        raise HTTPException(403, "Pass is not currently valid")

    request = (
        admin_supabase.table("permission_requests")
        .select("status")
        .eq("id", pass_data["request_id"])
        .single()
        .execute()
    ).data

    if request["status"] != "approved":
        raise HTTPException(403, "Permission is not approved")

    scan_time = now.isoformat()

    # Atomically claim the scan so duplicate requests cannot succeed.
    if data.action == "exit":
        if pass_data["exit_scanned_at"] is not None:
            raise HTTPException(409, "Exit has already been verified")

        update_query = (
            admin_supabase.table("digital_passes")
            .update({"exit_scanned_at": scan_time})
            .eq("id", pass_data["id"])
            .is_("exit_scanned_at", "null")
        )

    else:
        if pass_data["exit_scanned_at"] is None:
            raise HTTPException(409, "Exit must be verified before entry")

        if pass_data["entry_scanned_at"] is not None:
            raise HTTPException(409, "Entry has already been verified")

        update_query = (
            admin_supabase.table("digital_passes")
            .update({"entry_scanned_at": scan_time})
            .eq("id", pass_data["id"])
            .not_.is_("exit_scanned_at", "null")
            .is_("entry_scanned_at", "null")
        )

    updated = update_query.select("id").execute()

    if not updated.data:
        raise HTTPException(
            409,
            f"{data.action.capitalize()} has already been verified "
            "or the pass state has changed."
        )

    # Record successful verification.
    admin_supabase.table("pass_verification_events").insert({
        "pass_id": pass_data["id"],
        "verified_by": user["id"],
        "action": data.action,
        "result": "valid",
    }).execute()

    return {
        "valid": True,
        "message": f"{data.action.capitalize()} verified successfully",
        "pass_code": pass_data["pass_code"],
    }
