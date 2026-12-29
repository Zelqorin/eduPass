
from datetime import datetime, time, timedelta, timezone

from fastapi import APIRouter, Depends

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase

router = APIRouter(prefix="/dashboard", tags=["Dashboards"])

REPORTING_TIMEZONE = timezone(timedelta(hours=5, minutes=30), "Asia/Kolkata")


def _parse_iso_ts(value: str | None) -> float:
    if not value:
        return 0.0
    try:
        parsed = datetime.fromisoformat(value.replace("Z", "+00:00"))
        if parsed.tzinfo is None:
            parsed = parsed.replace(tzinfo=timezone.utc)
        return parsed.timestamp()
    except ValueError:
        return 0.0


def _exact_count(query) -> int:
    response = query.execute()
    if response is None:
        return 0
    if getattr(response, "count", None) is not None:
        return int(response.count)
    return len(response.data or [])


@router.get("/admin")
def admin_dashboard(
    user: dict = Depends(require_roles("admin")),
):
    today = datetime.now(REPORTING_TIMEZONE).date()
    start_local = datetime.combine(today, time.min, tzinfo=REPORTING_TIMEZONE)
    end_local = start_local + timedelta(days=1)
    start_utc = start_local.astimezone(timezone.utc)
    end_utc = end_local.astimezone(timezone.utc)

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

    # Exact institution-wide user counts (avoids PostgREST 1000-row cap).
    total_students = _exact_count(
        admin_supabase.table("profiles")
        .select("id", count="exact")
        .eq("role", "student")
        .limit(1)
    )
    total_faculty = _exact_count(
        admin_supabase.table("profiles")
        .select("id", count="exact")
        .eq("role", "faculty")
        .limit(1)
    )
    total_hods = _exact_count(
        admin_supabase.table("profiles")
        .select("id", count="exact")
        .eq("role", "hod")
        .limit(1)
    )

    # Exact all-time permission totals by status.
    total_pending = _exact_count(
        admin_supabase.table("permission_requests")
        .select("id", count="exact")
        .eq("status", "pending")
        .limit(1)
    )
    total_approved = _exact_count(
        admin_supabase.table("permission_requests")
        .select("id", count="exact")
        .eq("status", "approved")
        .limit(1)
    )
    total_rejected = _exact_count(
        admin_supabase.table("permission_requests")
        .select("id", count="exact")
        .eq("status", "rejected")
        .limit(1)
    )

    section_groups = {
        section["id"]: (
            section["department_id"],
            section["academic_year_id"],
        )
        for section in sections
    }
    today_counts = {
        (department["id"], year["id"]): {
            "pending_requests": 0,
            "approved_requests": 0,
            "rejected_requests": 0,
        }
        for department in departments
        for year in academic_years
    }
    all_time_counts = {
        (department["id"], year["id"]): {
            "pending_requests": 0,
            "approved_requests": 0,
            "rejected_requests": 0,
        }
        for department in departments
        for year in academic_years
    }

    # Member counts per department.
    dept_member_counts = {
        dept["id"]: {"students": 0, "faculty": 0, "hods": 0}
        for dept in departments
    }
    all_profiles = (
        admin_supabase.table("profiles")
        .select("department_id, role")
        .in_("role", ["student", "faculty", "hod"])
        .execute()
        .data
        or []
    )
    for profile in all_profiles:
        dept_counts = dept_member_counts.get(profile.get("department_id"))
        if dept_counts is None:
            continue
        role = profile.get("role")
        if role == "student":
            dept_counts["students"] += 1
        elif role == "faculty":
            dept_counts["faculty"] += 1
        elif role == "hod":
            dept_counts["hods"] += 1

    if section_groups:
        requests = (
            admin_supabase.table("permission_requests")
            .select("section_id, status, submitted_at")
            .in_("status", ["pending", "approved", "rejected"])
            .execute()
            .data
            or []
        )
        start_ts = start_utc.timestamp()
        end_ts = end_utc.timestamp()
        for request in requests:
            status_val = request.get("status")
            if status_val not in ("pending", "approved", "rejected"):
                continue
            group = section_groups.get(request.get("section_id"))
            if group not in all_time_counts:
                continue
            key = f"{status_val}_requests"
            all_time_counts[group][key] += 1

            submitted_ts = _parse_iso_ts(request.get("submitted_at"))
            if start_ts <= submitted_ts < end_ts:
                today_counts[group][key] += 1

    department_rows = []
    for department in departments:
        dept_id = department["id"]
        year_rows = [
            {
                "academic_year_id": year["id"],
                "academic_year_name": year["name"],
                "pending_requests": today_counts[(dept_id, year["id"])]["pending_requests"],
                "approved_requests": today_counts[(dept_id, year["id"])]["approved_requests"],
                "rejected_requests": today_counts[(dept_id, year["id"])]["rejected_requests"],
                "total_pending_requests": all_time_counts[(dept_id, year["id"])]["pending_requests"],
                "total_approved_requests": all_time_counts[(dept_id, year["id"])]["approved_requests"],
                "total_rejected_requests": all_time_counts[(dept_id, year["id"])]["rejected_requests"],
            }
            for year in academic_years
        ]
        members = dept_member_counts[dept_id]
        department_rows.append({
            "department_id": dept_id,
            "department_name": department["name"],
            "department_code": department["code"],
            "student_count": members["students"],
            "faculty_count": members["faculty"],
            "hod_count": members["hods"],
            "pending_requests": sum(year["pending_requests"] for year in year_rows),
            "approved_requests": sum(year["approved_requests"] for year in year_rows),
            "rejected_requests": sum(year["rejected_requests"] for year in year_rows),
            "total_pending_requests": sum(year["total_pending_requests"] for year in year_rows),
            "total_approved_requests": sum(year["total_approved_requests"] for year in year_rows),
            "total_rejected_requests": sum(year["total_rejected_requests"] for year in year_rows),
            "academic_years": year_rows,
        })

    return {
        "report_date": today.isoformat(),
        "timezone": "Asia/Kolkata",
        "totals": {
            "students": total_students,
            "faculty": total_faculty,
            "hods": total_hods,
            "departments": len(departments),
            "pending_permissions": total_pending,
            "approved_permissions": total_approved,
            "rejected_permissions": total_rejected,
        },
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
    from app.routers.hod import (
        _build_hod_decisions_map,
        _build_workflow_map,
        _get_hod_decision_status,
    )

    dept_id = user.get("department_id")

    # Look up department name for the HOD's department
    department_name = None
    section_ids: list[str] = []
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

        sections = (
            admin_supabase.table("sections")
            .select("id")
            .eq("department_id", dept_id)
            .execute()
        ).data or []
        section_ids = [item["id"] for item in sections]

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
        .select("id, permission_type_id, status, current_step_order")
        .in_("section_id", section_ids)
        .execute()
    ).data or []

    wf_map = _build_workflow_map([r["permission_type_id"] for r in requests])
    hod_decisions = _build_hod_decisions_map([r["id"] for r in requests], requests, wf_map)
    statuses = [_get_hod_decision_status(r, wf_map, hod_decisions) for r in requests]

    return {
        "department_sections": len(section_ids),
        "pending_requests": sum(s == "pending" for s in statuses),
        "approved_requests": sum(s == "approved" for s in statuses),
        "rejected_requests": sum(s == "rejected" for s in statuses),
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
