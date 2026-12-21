
from fastapi import HTTPException

from app.core.supabase import admin_supabase


def create_user(data):
    college_id = data.college_id.strip()
    email = f"{college_id.lower()}@users.edupass.invalid"

    # Validate before creating the Auth account.
    if data.role == "student" and not data.section_id:
        raise HTTPException(400, "Student section is required")

    if data.role == "faculty" and not data.employee_id:
        raise HTTPException(400, "Faculty employee ID is required")

    user_id = None

    try:
        auth_user = admin_supabase.auth.admin.create_user({
            "email": email,
            "password": data.password,
            "email_confirm": True,
        })

        user_id = str(auth_user.user.id)

        admin_supabase.table("profiles").insert({
            "id": user_id,
            "college_id": college_id,
            "full_name": data.full_name,
            "role": data.role,
            "department_id": (
                str(data.department_id) if data.department_id else None
            ),
            "must_change_password": True,
        }).execute()

        if data.role == "student":
            admin_supabase.table("students").insert({
                "profile_id": user_id,
                "roll_number": college_id,
                "section_id": str(data.section_id),
                "semester": data.semester,
            }).execute()

        elif data.role == "faculty":
            admin_supabase.table("faculty_profiles").insert({
                "profile_id": user_id,
                "employee_id": data.employee_id,
                "designation": data.designation,
            }).execute()

        return {
            "message": "User created successfully",
            "user_id": user_id,
        }

    except HTTPException:
        raise

    except Exception as e:
        # Roll back the Auth account if database provisioning fails.
        if user_id:
            try:
                admin_supabase.auth.admin.delete_user(user_id)
            except Exception:
                pass

        raise HTTPException(
            status_code=400,
            detail=f"User creation failed: {str(e)}",
        )
