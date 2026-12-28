
import logging

from fastapi import APIRouter, Header, HTTPException
from pydantic import BaseModel

from app.core.config import settings
from app.services.notification_service import send_push_notification
from app.services.scheduled_notifications import process_all_scheduled_notifications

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


@router.post("/process-scheduled-notifications")
def process_scheduled_notifications(
    x_webhook_secret: str | None = Header(default=None),
):
    """Process all due scheduled notifications.

    This endpoint is intended to be invoked by an external scheduler
    (cron, systemd timer, or cloud scheduler) on a regular interval
    (e.g. every minute). It runs all scheduled notification processors:

    - Permission expiry warnings (15 minutes before expiry)
    - Permission expiry notifications (at expiry time)
    - Pending approval reminders (2 accumulated working hours)

    Protected by the webhook secret to prevent unauthorized invocation.
    FCM failures are non-fatal: notification rows are persisted in
    Supabase regardless of FCM delivery outcome.
    """
    if x_webhook_secret != settings.WEBHOOK_SECRET:
        raise HTTPException(401, "Invalid webhook secret")

    try:
        result = process_all_scheduled_notifications(use_advisory_lock=True)
        return result
    except Exception as exc:
        logger.exception("Scheduled notification processing failed")
        raise HTTPException(
            status_code=500,
            detail="Scheduled notification processing failed",
        ) from exc
