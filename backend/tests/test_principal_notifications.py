from types import SimpleNamespace
from unittest.mock import MagicMock, patch

from fastapi.testclient import TestClient

from app.core.security import get_current_user
from app.main import app

client = TestClient(app)

PRINCIPAL_USER = {
    "id": "principal-1",
    "college_id": "PRIN001",
    "full_name": "Dr. Principal",
    "role": "principal",
    "department_id": None,
    "must_change_password": False,
    "is_active": True,
}

REQUEST_ID = "11111111-1111-1111-1111-111111111111"


def _mock_sb(rpc_data, request_row):
    sb = MagicMock()
    rpc_mock = MagicMock()
    rpc_mock.execute.return_value = SimpleNamespace(data=rpc_data)
    sb.rpc.return_value = rpc_mock

    table = MagicMock()
    table.select.return_value = table
    table.eq.return_value = table
    table.maybe_single.return_value = table
    table.execute.return_value = SimpleNamespace(data=request_row)
    sb.table.return_value = table
    return sb


@patch("app.routers.principal.notify_principal_approval")
@patch("app.routers.principal.admin_supabase")
def test_principal_approve_triggers_student_notification(mock_sb, mock_notify):
    request_row = {"id": REQUEST_ID, "student_id": "stu-1", "section_id": "sec-1"}
    configured = _mock_sb({"status": "approved", "pass_code": "PASS-999"}, request_row)
    mock_sb.rpc.side_effect = configured.rpc.side_effect
    mock_sb.rpc.return_value = configured.rpc.return_value
    mock_sb.table.return_value = configured.table.return_value

    app.dependency_overrides[get_current_user] = lambda: PRINCIPAL_USER
    try:
        resp = client.post(
            f"/api/v1/principal/requests/{REQUEST_ID}/decision",
            json={"decision": "approved", "remarks": "Approved"},
        )
    finally:
        app.dependency_overrides.clear()

    assert resp.status_code == 200
    assert resp.json()["status"] == "approved"
    mock_notify.assert_called_once_with(request_row, pass_code="PASS-999")


@patch("app.routers.principal.notify_rejection")
@patch("app.routers.principal.admin_supabase")
def test_principal_reject_triggers_student_notification(mock_sb, mock_notify):
    request_row = {"id": REQUEST_ID, "student_id": "stu-1", "section_id": "sec-1"}
    configured = _mock_sb({"status": "rejected"}, request_row)
    mock_sb.rpc.return_value = configured.rpc.return_value
    mock_sb.table.return_value = configured.table.return_value

    app.dependency_overrides[get_current_user] = lambda: PRINCIPAL_USER
    try:
        resp = client.post(
            f"/api/v1/principal/requests/{REQUEST_ID}/decision",
            json={"decision": "rejected", "remarks": "Missing documents"},
        )
    finally:
        app.dependency_overrides.clear()

    assert resp.status_code == 200
    assert resp.json()["status"] == "rejected"
    mock_notify.assert_called_once_with(
        request_row,
        {"id": "principal-1", "full_name": "Dr. Principal", "role": "principal"},
        "Missing documents",
    )


@patch("app.routers.principal.notify_principal_approval")
@patch("app.routers.principal.admin_supabase")
def test_principal_approve_succeeds_even_if_notification_raises(mock_sb, mock_notify):
    request_row = {"id": REQUEST_ID, "student_id": "stu-1", "section_id": "sec-1"}
    configured = _mock_sb({"status": "approved", "pass_code": "PASS-999"}, request_row)
    mock_sb.rpc.return_value = configured.rpc.return_value
    mock_sb.table.return_value = configured.table.return_value
    mock_notify.side_effect = RuntimeError("FCM down")

    app.dependency_overrides[get_current_user] = lambda: PRINCIPAL_USER
    try:
        resp = client.post(
            f"/api/v1/principal/requests/{REQUEST_ID}/decision",
            json={"decision": "approved"},
        )
    finally:
        app.dependency_overrides.clear()

    assert resp.status_code == 200
    assert resp.json()["status"] == "approved"
