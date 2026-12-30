from types import SimpleNamespace
from unittest.mock import MagicMock, patch

from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def _mock_supabase_auth_response(
    access_token: str = "new-access-token",
    refresh_token: str = "new-refresh-token",
    user_id: str = "user-123",
    expires_at: int = 1900000000,
    expires_in: int = 3600,
):
    session = SimpleNamespace(
        access_token=access_token,
        refresh_token=refresh_token,
        expires_at=expires_at,
        expires_in=expires_in,
    )
    user = SimpleNamespace(id=user_id)
    return SimpleNamespace(session=session, user=user)


def _mock_profile_table(profile_data):
    table = MagicMock()
    table.select.return_value = table
    table.eq.return_value = table
    table.maybe_single.return_value = table
    table.execute.return_value = SimpleNamespace(data=profile_data)
    return table


@patch("app.services.auth_service.admin_supabase")
@patch("app.services.auth_service.create_client")
def test_refresh_session_success(mock_create_client, mock_admin_supabase):
    auth_client = MagicMock()
    auth_client.auth.refresh_session.return_value = _mock_supabase_auth_response()
    mock_create_client.return_value = auth_client

    mock_admin_supabase.table.return_value = _mock_profile_table(
        {
            "id": "user-123",
            "college_id": "22CSE1047",
            "full_name": "Arjun",
            "role": "student",
            "must_change_password": False,
            "is_active": True,
        }
    )

    resp = client.post("/api/v1/auth/refresh", json={"refresh_token": "old-refresh-token"})

    assert resp.status_code == 200
    body = resp.json()
    assert body["access_token"] == "new-access-token"
    assert body["refresh_token"] == "new-refresh-token"
    assert body["token_type"] == "bearer"
    assert body["must_change_password"] is False
    assert body["expires_at"] == 1900000000
    assert body["expires_in"] == 3600
    auth_client.auth.refresh_session.assert_called_once_with("old-refresh-token")


@patch("app.services.auth_service.create_client")
def test_refresh_session_invalid_token_returns_401(mock_create_client):
    auth_client = MagicMock()
    auth_client.auth.refresh_session.side_effect = Exception("Invalid refresh token")
    mock_create_client.return_value = auth_client

    resp = client.post("/api/v1/auth/refresh", json={"refresh_token": "revoked-token"})

    assert resp.status_code == 401
    assert resp.json()["detail"] == "Invalid or expired refresh token"


@patch("app.services.auth_service.admin_supabase")
@patch("app.services.auth_service.create_client")
def test_refresh_session_inactive_user_returns_403(mock_create_client, mock_admin_supabase):
    auth_client = MagicMock()
    auth_client.auth.refresh_session.return_value = _mock_supabase_auth_response()
    mock_create_client.return_value = auth_client

    mock_admin_supabase.table.return_value = _mock_profile_table(
        {
            "id": "user-123",
            "college_id": "22CSE1047",
            "full_name": "Arjun",
            "role": "student",
            "must_change_password": False,
            "is_active": False,
        }
    )

    resp = client.post("/api/v1/auth/refresh", json={"refresh_token": "valid-refresh-token"})

    assert resp.status_code == 403
    assert resp.json()["detail"] == "Account is inactive or not provisioned"


def test_refresh_session_empty_token_returns_422():
    resp = client.post("/api/v1/auth/refresh", json={"refresh_token": ""})
    assert resp.status_code == 422


def test_refresh_session_whitespace_token_returns_401():
    resp = client.post("/api/v1/auth/refresh", json={"refresh_token": "   "})
    assert resp.status_code == 401
