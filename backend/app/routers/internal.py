
from fastapi import APIRouter, Header, HTTPException
from pydantic import BaseModel

from app.core.config import settings
from app.services.notification_service import send_push_notification

router = APIRouter(prefix="/internal", tags=["Internal"])


class NotificationEvent(BaseModel):
    record: dict


@router.post("/notification-created")
def notification_created(
    event: NotificationEvent,
    x_webhook_secret: str | None = Header(default=None),
):
    if x_webhook_secret != settings.WEBHOOK_SECRET:
        raise HTTPException(401, "Invalid webhook secret")

    record = event.record

    user_id = record.get("user_id")
    title = record.get("title")
    message = record.get("message")

    if not all([user_id, title, message]):
        raise HTTPException(400, "Invalid notification event")

    send_push_notification(user_id, title, message)

    return {"message": "Push notification dispatched"}
