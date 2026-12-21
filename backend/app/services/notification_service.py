
from firebase_admin import messaging

from app.core.supabase import admin_supabase


def send_push_notification(user_id: str, title: str, message: str):
    devices = (
        admin_supabase.table("device_tokens")
        .select("fcm_token")
        .eq("user_id", user_id)
        .execute()
    ).data

    if not devices:
        return

    for device in devices:
        try:
            notification = messaging.Message(
                notification=messaging.Notification(
                    title=title,
                    body=message,
                ),
                token=device["fcm_token"],
            )

            messaging.send(notification)

        except messaging.UnregisteredError:
            # Remove expired or unregistered device tokens.
            (
                admin_supabase.table("device_tokens")
                .delete()
                .eq("fcm_token", device["fcm_token"])
                .execute()
            )

        except Exception as error:
            print("FCM delivery failed:", str(error))
