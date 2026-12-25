
import logging

from firebase_admin import messaging
from firebase_admin.messaging import UnregisteredError

from app.core.firebase import get_firebase_app
from app.core.supabase import admin_supabase

logger = logging.getLogger(__name__)


def send_push_notification(user_id: str, title: str, message: str):
    """Send a push notification to all of a user's registered device tokens.

    Firebase is initialized (lazily) before sending, and the initialized app is
    passed explicitly to :func:`firebase_admin.messaging.send`. Unregistered
    tokens are removed from Supabase.

    Returns a delivery summary dict with ``sent``, ``failed``, ``skipped`` and
    ``reason`` fields:

    - Firebase unavailable: ``{"sent": 0, "failed": 0, "skipped": True,
      "reason": "firebase_unavailable"}``
    - Supabase token lookup failure: ``{"sent": 0, "failed": 0, "skipped": True,
      "reason": "device_lookup_failed"}``
    - No registered devices: ``{"sent": 0, "failed": 0, "skipped": False,
      "reason": "no_registered_devices"}``
    - Normal delivery: ``{"sent": n, "failed": m, "skipped": False,
      "reason": None}``

    Firebase/Supabase unavailability or delivery errors are logged and do not
    raise, so unrelated API workflows keep working.
    """
    try:
        app = get_firebase_app()
    except Exception as error:
        logger.error(
            "Firebase is not available; push notification for user %s was not sent: %s",
            user_id,
            error,
        )
        return {
            "sent": 0,
            "failed": 0,
            "skipped": True,
            "reason": "firebase_unavailable",
        }

    try:
        devices = (
            admin_supabase.table("device_tokens")
            .select("fcm_token")
            .eq("user_id", user_id)
            .execute()
        ).data or []
    except Exception as error:
        logger.error(
            "Failed to look up device tokens for user %s: %s",
            user_id,
            error,
        )
        return {
            "sent": 0,
            "failed": 0,
            "skipped": True,
            "reason": "device_lookup_failed",
        }

    if not devices:
        return {
            "sent": 0,
            "failed": 0,
            "skipped": False,
            "reason": "no_registered_devices",
        }

    sent = 0
    failed = 0

    for device in devices:
        token = device.get("fcm_token") if isinstance(device, dict) else None
        if not token:
            continue

        notification = messaging.Message(
            notification=messaging.Notification(title=title, body=message),
            token=token,
        )

        try:
            messaging.send(notification, app=app)
            sent += 1
        except UnregisteredError:
            # Remove expired or unregistered device tokens.
            try:
                admin_supabase.table("device_tokens").delete().eq("fcm_token", token).execute()
            except Exception as cleanup_error:
                logger.error(
                    "Failed to remove unregistered token %s: %s",
                    token,
                    cleanup_error,
                )
            failed += 1
        except Exception as error:
            logger.error("FCM delivery failed for token %s: %s", token, error)
            failed += 1

    return {
        "sent": sent,
        "failed": failed,
        "skipped": False,
        "reason": None,
    }
