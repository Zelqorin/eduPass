
from fastapi import HTTPException, status
from supabase import create_client

from app.core.supabase import admin_supabase

from app.core.config import settings


def login_user(college_id: str, password: str):
    email = f"{college_id.strip().lower()}@users.edupass.invalid"

    try:
        # Create a separate client for each login request.
        # This avoids sharing authentication session state across users.
        auth_client = create_client(
            settings.SUPABASE_URL,
            settings.SUPABASE_ANON_KEY,
        )

        auth_response = auth_client.auth.sign_in_with_password({
            "email": email,
            "password": password,
        })

        if not auth_response.session or not auth_response.user:
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Invalid college ID or password",
            )

        user_id = str(auth_response.user.id)

        profile_response = (
            # Admin client is used only inside the backend.
            admin_supabase.table("profiles")
            .select("id, college_id, full_name, role, must_change_password, is_active")
            .eq("id", user_id)
            .maybe_single()
            .execute()
        )

        profile = profile_response.data

        if not profile or not profile["is_active"]:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="Account is inactive or not provisioned",
            )

        return {
            "access_token": auth_response.session.access_token,
            "refresh_token": auth_response.session.refresh_token,
            "token_type": "bearer",
            "must_change_password": profile["must_change_password"],
            "expires_at": getattr(auth_response.session, "expires_at", None),
            "expires_in": getattr(auth_response.session, "expires_in", None),
        }

    except HTTPException:
        raise

    except Exception:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid college ID or password",
        )


def refresh_user_session(refresh_token: str):
    clean_refresh_token = refresh_token.strip()
    if not clean_refresh_token:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or expired refresh token",
        )

    try:
        # Use a separate client per refresh request to avoid sharing session state.
        auth_client = create_client(
            settings.SUPABASE_URL,
            settings.SUPABASE_ANON_KEY,
        )

        auth_response = auth_client.auth.refresh_session(clean_refresh_token)

        if not auth_response.session or not auth_response.user:
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Invalid or expired refresh token",
            )

        user_id = str(auth_response.user.id)

        profile_response = (
            admin_supabase.table("profiles")
            .select("id, college_id, full_name, role, must_change_password, is_active")
            .eq("id", user_id)
            .maybe_single()
            .execute()
        )

        profile = profile_response.data

        if not profile or not profile["is_active"]:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="Account is inactive or not provisioned",
            )

        return {
            "access_token": auth_response.session.access_token,
            "refresh_token": auth_response.session.refresh_token,
            "token_type": "bearer",
            "must_change_password": profile["must_change_password"],
            "expires_at": getattr(auth_response.session, "expires_at", None),
            "expires_in": getattr(auth_response.session, "expires_in", None),
        }

    except HTTPException:
        raise

    except Exception:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or expired refresh token",
        )
