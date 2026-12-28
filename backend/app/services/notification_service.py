
import logging

from firebase_admin import messaging
from firebase_admin.messaging import UnregisteredError

from app.core.firebase import get_firebase_app
from app.core.supabase import admin_supabase

logger = logging.getLogger(__name__)

# Maximum number of retry attempts for transient multicast failures.
MAX_SEND_RETRIES = 2

# Firebase Admin SDK multicast limit: up to 500 tokens per call.
MULTICAST_TOKEN_LIMIT = 500


def send_push_notification(
    user_id: str,
    title: str,
    message: str,
    data: dict | None = None,
):
    """Send a push notification to all of a user's registered device tokens.

    Uses Firebase Admin SDK multicast (send_each_for_multicast) for efficient
    delivery to multiple devices in a single API call. Delivery failures for
    one device do not prevent delivery to other devices.

    Optional ``data`` is merged into the FCM data payload so clients can use
    it for navigation (e.g. request_id, event_type).

    Returns a delivery summary dict with ``sent``, ``failed``, ``skipped``
    and ``reason`` fields:

    - Firebase unavailable: ``{"sent": 0, "failed": 0, "skipped": True,
      "reason": "firebase_unavailable"}``
    - Supabase token lookup failure: ``{"sent": 0, "failed": 0, "skipped": True,
      "reason": "device_lookup_failed"}``
    - No registered devices: ``{"sent": 0, "failed": 0, "skipped": False,
      "reason": "no_registered_devices"}``
    - Normal delivery: ``{"sent": n, "failed": m, "skipped": False,
      "reason": None}``

    Permanently invalid tokens (UnregisteredError) are removed from Supabase.
    Transient failures are retried up to MAX_SEND_RETRIES times before being
    counted as failed; the token is NOT removed for transient failures.

    Firebase/Supabase unavailability or delivery errors are logged and do not
    raise, so unrelated API workflows keep working.
    """
    try:
        app = get_firebase_app()
    except Exception:
        logger.exception(
            "Firebase initialization failed for user %s",
            user_id,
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
    except Exception:
        logger.exception(
            "Device token lookup failed for user %s",
            user_id,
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

    # Extract valid tokens, preserving order for response mapping.
    tokens = []
    for device in devices:
        token = device.get("fcm_token") if isinstance(device, dict) else None
        if token:
            tokens.append(token)

    if not tokens:
        return {
            "sent": 0,
            "failed": 0,
            "skipped": False,
            "reason": "no_registered_devices",
        }

    # Base FCM data payload, extended with caller-supplied data when provided.
    fcm_data = {
        "click_action": "NOTIFICATIONS",
        "screen": "notifications",
    }
    if data:
        fcm_data.update(data)

    sent = 0
    failed = 0
    tokens_to_remove = []

    # Process tokens in chunks respecting Firebase multicast limits.
    for chunk_start in range(0, len(tokens), MULTICAST_TOKEN_LIMIT):
        chunk_tokens = tokens[chunk_start:chunk_start + MULTICAST_TOKEN_LIMIT]

        multicast_message = messaging.MulticastMessage(
            notification=messaging.Notification(title=title, body=message),
            data=fcm_data,
            tokens=chunk_tokens,
        )

        # Send with bounded retry for transient systemic failures.
        response = None
        for attempt in range(MAX_SEND_RETRIES):
            try:
                response = messaging.send_each_for_multicast(
                    multicast_message, app=app
                )
                break
            except UnregisteredError:
                # All tokens in this chunk are unregistered - mark for removal.
                tokens_to_remove.extend(chunk_tokens)
                failed += len(chunk_tokens)
                response = None
                break
            except Exception:
                if attempt == MAX_SEND_RETRIES - 1:
                    logger.exception(
                        "Multicast send failed for user %s after %d attempts",
                        user_id,
                        MAX_SEND_RETRIES,
                    )
                    failed += len(chunk_tokens)
                # else: retry on next iteration

        if response is None:
            # All retry attempts exhausted or all tokens unregistered.
            continue

        # Log chunk-level delivery counts without exposing token values.
        logger.info(
            "Multicast chunk delivered for user %s: %d sent, %d failed",
            user_id,
            getattr(response, "success_count", 0),
            getattr(response, "failure_count", 0),
        )

        # Map individual responses back to tokens using index position.
        for i, msg_response in enumerate(response.responses):
            token = chunk_tokens[i]
            if msg_response.success:
                sent += 1
            else:
                exception = msg_response.exception
                if isinstance(exception, UnregisteredError):
                    # Permanently invalid token - remove from Supabase.
                    tokens_to_remove.append(token)
                else:
                    # Transient failure - do not delete token.
                    logger.error(
                        "FCM delivery failed for a device of user %s: %s (%s)",
                        user_id,
                        type(exception).__name__,
                        getattr(exception, "code", "unknown"),
                    )
                failed += 1

    # Remove permanently invalid tokens from Supabase.
    for token in tokens_to_remove:
        try:
            admin_supabase.table("device_tokens").delete().eq("fcm_token", token).execute()
        except Exception:
            logger.error(
                "Failed to remove invalid token for user %s",
                user_id,
            )

    return {
        "sent": sent,
        "failed": failed,
        "skipped": False,
        "reason": None,
    }
