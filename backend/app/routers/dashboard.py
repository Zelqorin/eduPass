
from datetime import datetime, time, timedelta, timezone

from fastapi import APIRouter, Depends

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase

router = APIRouter(prefix="/dashboard", tags=["Dashboards"])

REPORTING_TIMEZONE = timezone(timedelta(hours=5, minutes=30), "Asia/Kolkata")


@router.get("/admin")
def admin_dashboard(
    user: dict = Depends(require_roles("admin")),
):
    today = datetime.now(REPORTING_TIMEZONE).date()
    start_local = datetime.combine(today, time.min, tzinfo=REPORTING_TIMEZONE)
    end_local = start_local + timedelta(days=1)

    departments = (
        admin_supabase.table("departments")
        .select("id, name, code")
        .order("name")
        .execute()
        .data
        or []
    )
    academic_years = (
        admin_supabase.table("academic_years")
        .select("id, name")
        .order("start_date", desc=True)
        .execute()
        .data
        or []
    )
    sections = (
        admin_supabase.table("sections")
        .select("id, department_id, academic_year_id")
        .execute()
        .data
        or []
    )

    section_groups = {
        section["id"]: (
            section["department_id"],
            section["academic_year_id"],
        )
        for section in sections
    }
    counts = {
        (department["id"], year["id"]): {
            "pending_requests": 0,
            "approved_requests": 0,
        }
        for department in departments
        for year in academic_years
    }

    if section_groups:
        requests = (
            admin_supabase.table("permission_requests")
            .select("section_id, status")
            .gte("submitted_at", start_local.astimezone(timezone.utc).isoformat())
            .lt("submitted_at", end_local.astimezone(timezone.utc).isoformat())
            .in_("status", ["pending", "approved"])
            .execute()
            .data
            or []
        )
        for request in requests:
            group = section_groups.get(request["section_id"])
            if group in counts and request["status"] in ("pending", "approved"):
                counts[group][f'{request["status"]}_requests'] += 1

    department_rows = []
    for department in departments:
        year_rows = [
            {
                "academic_year_id": year["id"],
                "academic_year_name": year["name"],
                **counts[(department["id"], year["id"])],
            }
            for year in academic_years
        ]
        department_rows.append({
            "department_id": department["id"],
            "department_name": department["name"],
            "department_code": department["code"],
            "pending_requests": sum(
                year["pending_requests"] for year in year_rows
            ),
            "approved_requests": sum(
                year["approved_requests"] for year in year_rows
            ),
            "academic_years": year_rows,
        })

    return {
        "report_date": today.isoformat(),
        "timezone": "Asia/Kolkata",
        "departments": department_rows,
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

    # Look up department name for the HOD's department
    department_name = None
    dept_id = user.get("department_id")
    if dept_id:
        dept = (
            admin_supabase.table("departments")
            .select("name")
            .eq("id", dept_id)
            .maybe_single()
            .execute()
        ).data
        if dept:
            department_name = dept["name"]

    if not section_ids:
        return {
            "department_sections": 0,
            "pending_requests": 0,
            "approved_requests": 0,
            "rejected_requests": 0,
            "department_name": department_name,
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
        "department_name": department_name,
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
