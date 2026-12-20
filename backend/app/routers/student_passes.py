
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase

router = APIRouter(prefix="/student/passes", tags=["Student Passes"])


@router.get("/active")
def active_passes(
    user: dict = Depends(require_roles("student")),
):
    requests = (
        admin_supabase.table("permission_requests")
        .select("id, status, start_at, end_at, permission_types(name)")
        .eq("student_id", user["id"])
        .eq("status", "approved")
        .execute()
    ).data

    passes = []

    for request in requests:
        digital_pass = (
            admin_supabase.table("digital_passes")
            .select("pass_code, valid_from, valid_until, is_revoked")
            .eq("request_id", request["id"])
            .maybe_single()
            .execute()
        ).data

        if digital_pass and not digital_pass["is_revoked"]:
            passes.append({
                "request_id": request["id"],
                "permission_type": request["permission_types"]["name"],
                "pass_code": digital_pass["pass_code"],
                "valid_from": digital_pass["valid_from"],
                "valid_until": digital_pass["valid_until"],
            })

    return passes


@router.get("/{request_id}/qr-token")
def get_qr_token(
    request_id: UUID,
    user: dict = Depends(require_roles("student")),
):
    try:
        result = admin_supabase.rpc(
            "rotate_pass_qr_token",
            {
                "p_request_id": str(request_id),
                "p_student_id": user["id"],
            },
        ).execute()

        if not result.data:
            raise HTTPException(404, "Pass not found")

        return result.data

    except HTTPException:
        raise

    except Exception:
        raise HTTPException(400, "Unable to generate QR token")
