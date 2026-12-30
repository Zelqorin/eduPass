from types import SimpleNamespace
from unittest.mock import MagicMock, patch

from fastapi.testclient import TestClient

from app.core.security import get_current_user
from app.main import app

client = TestClient(app)


def _fake_user(user_id: str = "user-123", role: str = "student"):
    return {
        "id": user_id,
        "college_id": "22CSE1047",
        "full_name": "Test User",
        "role": role,
        "department_id": "dept-1",
        "must_change_password": False,
        "is_active": True,
    }


@patch("app.routers.notifications.admin_supabase")
def test_clear_all_notifications_deletes_only_current_user(mock_admin_supabase):
    table = MagicMock()
    table.delete.return_value = table
    table.eq.return_value = table
    table.execute.return_value = SimpleNamespace(data=[{"id": "n-1"}, {"id": "n-2"}])
    mock_admin_supabase.table.return_value = table

    app.dependency_overrides[get_current_user] = lambda: _fake_user("user-abc", "faculty")
    try:
        resp = client.delete("/api/v1/notifications/")
    finally:
        app.dependency_overrides.clear()

    assert resp.status_code == 200
    assert resp.json()["message"] == "All notifications cleared"
    mock_admin_supabase.table.assert_called_once_with("notifications")
    table.delete.assert_called_once()
    table.eq.assert_called_once_with("user_id", "user-abc")
    table.execute.assert_called_once()


@patch("app.routers.notifications.admin_supabase")
def test_clear_all_notifications_works_when_empty(mock_admin_supabase):
    table = MagicMock()
    table.delete.return_value = table
    table.eq.return_value = table
    table.execute.return_value = SimpleNamespace(data=[])
    mock_admin_supabase.table.return_value = table

    app.dependency_overrides[get_current_user] = lambda: _fake_user("user-empty", "student")
    try:
        resp = client.delete("/api/v1/notifications/")
    finally:
        app.dependency_overrides.clear()

    assert resp.status_code == 200
    assert resp.json()["message"] == "All notifications cleared"
    table.eq.assert_called_once_with("user_id", "user-empty")


def test_clear_all_notifications_requires_auth():
    resp = client.delete("/api/v1/notifications/")
    assert resp.status_code in (401, 403)
