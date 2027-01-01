
from fastapi import APIRouter, Depends, HTTPException, Query

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase

router = APIRouter(prefix="/cr", tags=["CR Workspace"])

MAX_CRS_PER_SECTION = 4


def get_active_cr_section(user_id: str):
    result = (
        admin_supabase.table("cr_assignments")
        .select("section_id")
        .eq("student_id", user_id)
        .maybe_single()
        .execute()
    )

    if not result or not result.data:
        raise HTTPException(403, "You are not currently assigned as a CR")

    return result.data["section_id"]


def _related_record(value):
    if isinstance(value, list):
        return value[0] if value else {}
    return value or {}


def _load_section_metadata(section_id: str) -> dict:
    section_resp = (
        admin_supabase.table("sections")
        .select(
            "id, name, "
            "department:departments(name, code), "
            "academic_year:academic_years(name)"
        )
        .eq("id", section_id)
        .maybe_single()
        .execute()
    )
    section = (section_resp.data if section_resp else None) or {}

    crs = (
        admin_supabase.table("cr_assignments")
        .select("student_id")
        .eq("section_id", section_id)
        .execute()
    ).data or []

    dept = _related_record(section.get("department"))
    year = _related_record(section.get("academic_year"))
    return {
        "section_id": section_id,
        "section_name": section.get("name") or "",
        "department_code": dept.get("code") or dept.get("name") or "",
        "academic_year": year.get("name") or "",
        "cr_ids": {c["student_id"] for c in crs},
        "cr_count": len(crs),
        "max_crs": MAX_CRS_PER_SECTION,
    }


@router.get("/status")
def cr_status(user: dict = Depends(require_roles("student"))):
    assignment = (
        admin_supabase.table("cr_assignments")
        .select("section_id")
        .eq("student_id", user["id"])
        .maybe_single()
        .execute()
    )

    if not assignment or not assignment.data:
        return {
            "is_cr": False,
            "section_id": None,
            "section_name": "",
            "department_code": "",
            "academic_year": "",
            "cr_count": 0,
            "max_crs": MAX_CRS_PER_SECTION,
        }

    meta = _load_section_metadata(assignment.data["section_id"])
    return {
        "is_cr": True,
        "section_id": meta["section_id"],
        "section_name": meta["section_name"],
        "department_code": meta["department_code"],
        "academic_year": meta["academic_year"],
        "cr_count": meta["cr_count"],
        "max_crs": meta["max_crs"],
    }


@router.get("/section")
def cr_section(user: dict = Depends(require_roles("student"))):
    """Strictly view-only section roster and permission counts for the active CR."""
    section_id = get_active_cr_section(user["id"])
    meta = _load_section_metadata(section_id)

    students = (
        admin_supabase.table("students")
        .select("profile_id, roll_number, semester, profiles!inner(full_name)")
        .eq("section_id", section_id)
        .order("roll_number")
        .execute()
    ).data or []

    requests = (
        admin_supabase.table("permission_requests")
        .select(
            "student_id, status, created_at, "
            "permission_types(name)"
        )
        .eq("section_id", section_id)
        .order("created_at", desc=True)
        .execute()
    ).data or []

    approved_total = 0
    pending_total = 0
    rejected_total = 0
    stats: dict[str, dict] = {}
    for req in requests:
        st = (req.get("status") or "").lower()
        if st == "approved":
            approved_total += 1
        elif st == "pending":
            pending_total += 1
        elif st == "rejected":
            rejected_total += 1

        sid = req["student_id"]
        entry = stats.get(sid)
        if entry is None:
            entry = {
                "total": 0,
                "approved": 0,
                "pending": 0,
                "latest_status": st or None,
                "latest_permission_type": (req.get("permission_types") or {}).get("name"),
            }
            stats[sid] = entry
        entry["total"] += 1
        if st == "approved":
            entry["approved"] += 1
        elif st == "pending":
            entry["pending"] += 1

    roster = []
    for st_row in students:
        sid = st_row["profile_id"]
        entry = stats.get(sid) or {}
        roster.append({
            "roll_number": st_row.get("roll_number") or "",
            "full_name": (st_row.get("profiles") or {}).get("full_name") or "Student",
            "semester": st_row.get("semester"),
            "is_cr": sid in meta["cr_ids"],
            "latest_status": entry.get("latest_status"),
            "latest_permission_type": entry.get("latest_permission_type"),
            "total_requests": entry.get("total", 0),
            "approved_requests": entry.get("approved", 0),
            "pending_requests": entry.get("pending", 0),
        })

    return {
        "section_id": meta["section_id"],
        "section_name": meta["section_name"],
        "department_code": meta["department_code"],
        "academic_year": meta["academic_year"],
        "cr_count": meta["cr_count"],
        "max_crs": meta["max_crs"],
        "total_students": len(roster),
        "approved_count": approved_total,
        "pending_count": pending_total,
        "rejected_count": rejected_total,
        "students": roster,
    }


@router.get("/requests")
def cr_requests(
    status: str | None = Query(default=None),
    user: dict = Depends(require_roles("student")),
):
    section_id = get_active_cr_section(user["id"])

    query = (
        admin_supabase.table("permission_requests")
        .select("""
            id,
            reason,
            start_at,
            end_at,
            status,
            students!inner (
                roll_number,
                profiles!inner (full_name)
            ),
            permission_types!inner (name)
        """)
        .eq("section_id", section_id)
        .order("created_at", desc=True)
    )

    if status:
        query = query.eq("status", status)

    result = query.execute()

    # Return only the five fields permitted for CRs.
    requests = []
    for item in result.data:
        student = item["students"]
        requests.append({
            "student_name": student["profiles"]["full_name"],
            "roll_number": student["roll_number"],
            "permission_type": item["permission_types"]["name"],
            "permission_date": item["start_at"],
            "current_status": item["status"],
        })

    return requests
