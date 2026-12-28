
from datetime import datetime, time, timedelta, timezone

from fastapi import APIRouter, Depends

from app.core.permissions import require_roles
from app.core.supabase import admin_supabase

router = APIRouter(prefix="/dashboard", tags=["Dashboards"])

REPORTING_TIMEZONE = timezone(timedelta(hours=5, minutes=30), "Asia/Kolkata")
RECENT_ACTIVITY_LIMIT = 12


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


def _fetch_recent_admin_activity(
    department_by_id: dict[str, dict],
    section_by_id: dict[str, dict],
    year_by_id: dict[str, dict],
) -> list[dict]:
    items: list[dict] = []

    recent_profiles = (
        admin_supabase.table("profiles")
        .select("id, college_id, full_name, role, department_id, is_active, created_at, updated_at")
        .in_("role", ["student", "faculty", "hod"])
        .order("updated_at", desc=True)
        .limit(8)
        .execute()
        .data
        or []
    )
    for profile in recent_profiles:
        dept = department_by_id.get(profile.get("department_id"))
        dept_label = dept["code"] if dept else "Unassigned"
        created_at = profile.get("created_at")
        updated_at = profile.get("updated_at")
        is_update = (
            bool(updated_at)
            and bool(created_at)
            and abs(_parse_iso_ts(updated_at) - _parse_iso_ts(created_at)) > 5
        )
        role_label = {
            "student": "Student",
            "faculty": "Faculty",
            "hod": "HOD",
        }.get(profile.get("role"), "User")
        action = "updated" if is_update else "added"
        items.append({
            "id": f"profile-{profile['id']}",
            "type": profile.get("role") or "user",
            "title": f"{role_label} {action}: {profile['full_name']}",
            "description": f"{profile['college_id']} · {dept_label}",
            "status": "active" if profile.get("is_active", True) else "inactive",
            "timestamp": updated_at or created_at or "",
        })

    recent_departments = (
        admin_supabase.table("departments")
        .select("id, name, code, created_at")
        .order("created_at", desc=True)
        .limit(5)
        .execute()
        .data
        or []
    )
    for dept in recent_departments:
        items.append({
            "id": f"department-{dept['id']}",
            "type": "department",
            "title": f"Department created: {dept['name']}",
            "description": f"Code · {dept['code']}",
            "status": "active",
            "timestamp": dept.get("created_at") or "",
        })

    recent_years = (
        admin_supabase.table("academic_years")
        .select("id, name, is_active, created_at")
        .order("created_at", desc=True)
        .limit(4)
        .execute()
        .data
        or []
    )
    for year in recent_years:
        items.append({
            "id": f"academic-year-{year['id']}",
            "type": "academic_year",
            "title": f"Academic year created: {year['name']}",
            "description": "Active academic cycle" if year.get("is_active") else "Inactive academic cycle",
            "status": "active" if year.get("is_active") else "inactive",
            "timestamp": year.get("created_at") or "",
        })

    recent_sections = (
        admin_supabase.table("sections")
        .select("id, name, department_id, academic_year_id, created_at")
        .order("created_at", desc=True)
        .limit(4)
        .execute()
        .data
        or []
    )
    for section in recent_sections:
        dept = department_by_id.get(section.get("department_id"))
        year = year_by_id.get(section.get("academic_year_id"))
        dept_label = dept["code"] if dept else "Unknown dept"
        year_label = year["name"] if year else "Unknown year"
        items.append({
            "id": f"section-{section['id']}",
            "type": "section",
            "title": f"Section created: {section['name']}",
            "description": f"{dept_label} · {year_label}",
            "status": "active",
            "timestamp": section.get("created_at") or "",
        })

    recent_assignments = (
        admin_supabase.table("faculty_section_assignments")
        .select("id, faculty_id, section_id, created_at, faculty_profiles(profiles(full_name))")
        .order("created_at", desc=True)
        .limit(5)
        .execute()
        .data
        or []
    )
    for assignment in recent_assignments:
        faculty_profile = assignment.get("faculty_profiles") or {}
        profile_info = faculty_profile.get("profiles") or {}
        faculty_name = profile_info.get("full_name") or "Faculty member"
        section = section_by_id.get(assignment.get("section_id"))
        if section:
            dept = department_by_id.get(section.get("department_id"))
            year = year_by_id.get(section.get("academic_year_id"))
            parts = [
                dept["code"] if dept else "",
                year["name"] if year else "",
                f"Section {section['name']}",
            ]
            desc = " · ".join(part for part in parts if part)
        else:
            desc = "Section assignment"
        items.append({
            "id": f"assignment-{assignment['id']}",
            "type": "faculty_assignment",
            "title": f"Faculty assigned: {faculty_name}",
            "description": desc,
            "status": "assigned",
            "timestamp": assignment.get("created_at") or "",
        })

    recent_categories = (
        admin_supabase.table("permission_types")
        .select("id, code, name, is_active, created_at")
        .order("created_at", desc=True)
        .limit(4)
        .execute()
        .data
        or []
    )
    for category in recent_categories:
        items.append({
            "id": f"category-{category['id']}",
            "type": "permission_category",
            "title": f"Category created: {category['name']}",
            "description": f"Code · {category['code']}",
            "status": "active" if category.get("is_active", True) else "inactive",
            "timestamp": category.get("created_at") or "",
        })

    items.sort(key=lambda item: _parse_iso_ts(item.get("timestamp")), reverse=True)
    return items[:RECENT_ACTIVITY_LIMIT]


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
        .select("id, name, code, created_at")
        .order("name")
        .execute()
        .data
        or []
    )
    academic_years = (
        admin_supabase.table("academic_years")
        .select("id, name, is_active, created_at")
        .order("start_date", desc=True)
        .execute()
        .data
        or []
    )
    sections = (
        admin_supabase.table("sections")
        .select("id, name, department_id, academic_year_id")
        .execute()
        .data
        or []
    )

    department_by_id = {dept["id"]: dept for dept in departments}
    year_by_id = {year["id"]: year for year in academic_years}
    section_by_id = {section["id"]: section for section in sections}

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

    recent_activity = _fetch_recent_admin_activity(
        department_by_id=department_by_id,
        section_by_id=section_by_id,
        year_by_id=year_by_id,
    )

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
        "recent_activity": recent_activity,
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
