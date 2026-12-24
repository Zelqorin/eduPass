
from datetime import datetime, timedelta, timezone

from fastapi import APIRouter, Depends

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase

router = APIRouter(prefix="/dashboard", tags=["Dashboards"])


def _parse_iso(ts: str) -> datetime:
    return datetime.fromisoformat(ts.replace("Z", "+00:00"))


@router.get("/admin")
def admin_dashboard(
    user: dict = Depends(require_roles("admin")),
):
    profiles = (
        admin_supabase.table("profiles")
        .select("id, role, is_active")
        .execute()
    ).data or []

    departments = (
        admin_supabase.table("departments")
        .select("id, name, code")
        .execute()
    ).data or []

    sections = (
        admin_supabase.table("sections")
        .select("id, department_id")
        .execute()
    ).data or []

    requests = (
        admin_supabase.table("permission_requests")
        .select("id, section_id, status, start_at, end_at, created_at")
        .execute()
    ).data or []

    now = datetime.now(timezone.utc)
    expiring_cutoff = now + timedelta(hours=24)

    total_students = sum(1 for p in profiles if p.get("role") == "student" and p.get("is_active", True))
    total_faculty = sum(1 for p in profiles if p.get("role") == "faculty" and p.get("is_active", True))
    total_hods = sum(1 for p in profiles if p.get("role") == "hod" and p.get("is_active", True))

    pending_requests = sum(1 for r in requests if r.get("status") == "pending")
    approved_requests = sum(1 for r in requests if r.get("status") == "approved")
    rejected_requests = sum(1 for r in requests if r.get("status") == "rejected")

    currently_outside = 0
    expiring_soon = 0
    outside_by_section: dict[str, int] = {}
    requests_by_section: dict[str, int] = {}
    trends_by_date: dict[str, dict[str, int]] = {}

    for r in requests:
        sec_id = r.get("section_id")
        if sec_id:
            requests_by_section[sec_id] = requests_by_section.get(sec_id, 0) + 1

        created_at = r.get("created_at") or ""
        date_key = created_at[:10] if len(created_at) >= 10 else ""
        if date_key:
            bucket = trends_by_date.setdefault(
                date_key, {"approved": 0, "pending": 0, "rejected": 0}
            )
            status = r.get("status")
            if status in bucket:
                bucket[status] += 1

        if r.get("status") == "approved":
            try:
                start_dt = _parse_iso(r["start_at"])
                end_dt = _parse_iso(r["end_at"])
                if start_dt <= now <= end_dt:
                    currently_outside += 1
                    if sec_id:
                        outside_by_section[sec_id] = outside_by_section.get(sec_id, 0) + 1
                if now <= end_dt <= expiring_cutoff:
                    expiring_soon += 1
            except Exception:
                pass

    section_to_dept = {s["id"]: s.get("department_id") for s in sections if s.get("id")}
    dept_requests: dict[str, int] = {}
    dept_outside: dict[str, int] = {}

    for sec_id, count in requests_by_section.items():
        dept_id = section_to_dept.get(sec_id)
        if dept_id:
            dept_requests[dept_id] = dept_requests.get(dept_id, 0) + count

    for sec_id, count in outside_by_section.items():
        dept_id = section_to_dept.get(sec_id)
        if dept_id:
            dept_outside[dept_id] = dept_outside.get(dept_id, 0) + count

    department_breakdown = [
        {
            "department": d.get("code") or d.get("name") or "Unknown",
            "requests": dept_requests.get(d["id"], 0),
            "outside": dept_outside.get(d["id"], 0),
        }
        for d in departments
    ]

    trends = [
        {"date": date_key, **counts}
        for date_key, counts in sorted(trends_by_date.items())[-7:]
    ]

    return {
        "total_students": total_students,
        "total_faculty": total_faculty,
        "total_hods": total_hods,
        "total_departments": len(departments),
        "pending_requests": pending_requests,
        "approved_requests": approved_requests,
        "rejected_requests": rejected_requests,
        "currently_outside": currently_outside,
        "expiring_soon": expiring_soon,
        "trends": trends,
        "department_breakdown": department_breakdown,
    }


@router.get("/faculty")
def faculty_dashboard(
    user: dict = Depends(require_roles("faculty")),
):
    assignments = (
        admin_supabase.table("faculty_section_assignments")
        .select("section_id")
        .eq("faculty_id", user["id"])
        .execute()
    ).data

    section_ids = [item["section_id"] for item in assignments]

    if not section_ids:
        return {
            "assigned_sections": 0,
            "pending_requests": 0,
            "approved_requests": 0,
            "rejected_requests": 0,
        }

    requests = (
        admin_supabase.table("permission_requests")
        .select("id, status")
        .in_("section_id", section_ids)
        .execute()
    ).data

    return {
        "assigned_sections": len(section_ids),
        "pending_requests": sum(r["status"] == "pending" for r in requests),
        "approved_requests": sum(r["status"] == "approved" for r in requests),
        "rejected_requests": sum(r["status"] == "rejected" for r in requests),
    }


@router.get("/hod")
def hod_dashboard(
    user: dict = Depends(require_roles("hod")),
):
    sections = (
        admin_supabase.table("sections")
        .select("id")
        .eq("department_id", user["department_id"])
        .execute()
    ).data

    section_ids = [item["id"] for item in sections]

    if not section_ids:
        return {
            "department_sections": 0,
            "pending_requests": 0,
            "approved_requests": 0,
            "rejected_requests": 0,
        }

    requests = (
        admin_supabase.table("permission_requests")
        .select("id, status")
        .in_("section_id", section_ids)
        .execute()
    ).data

    return {
        "department_sections": len(section_ids),
        "pending_requests": sum(r["status"] == "pending" for r in requests),
        "approved_requests": sum(r["status"] == "approved" for r in requests),
        "rejected_requests": sum(r["status"] == "rejected" for r in requests),
    }


@router.get("/faculty/currently-outside")
def currently_outside(
    user: dict = Depends(require_roles("faculty")),
):
    assignments = (
        admin_supabase.table("faculty_section_assignments")
        .select("section_id")
        .eq("faculty_id", user["id"])
        .execute()
    ).data

    section_ids = [item["section_id"] for item in assignments]

    if not section_ids:
        return []

    requests = (
        admin_supabase.table("permission_requests")
        .select("""
            id, start_at, end_at,
            students!inner (
                roll_number,
                profiles!inner(full_name)
            ),
            permission_types!inner(name)
        """)
        .in_("section_id", section_ids)
        .eq("status", "approved")
        .execute()
    ).data

    from datetime import datetime, timezone
    now = datetime.now(timezone.utc)

    return [
        {
            "request_id": r["id"],
            "student_name": r["students"]["profiles"]["full_name"],
            "roll_number": r["students"]["roll_number"],
            "permission_type": r["permission_types"]["name"],
            "start_at": r["start_at"],
            "end_at": r["end_at"],
        }
        for r in requests
        if datetime.fromisoformat(r["start_at"].replace("Z", "+00:00"))
        <= now
        <= datetime.fromisoformat(r["end_at"].replace("Z", "+00:00"))
    ]
