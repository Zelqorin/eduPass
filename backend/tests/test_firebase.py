import sys
import unittest
from pathlib import Path
from types import SimpleNamespace
from unittest.mock import MagicMock, patch

BACKEND_DIR = Path(__file__).resolve().parents[1]
if str(BACKEND_DIR) not in sys.path:
    sys.path.insert(0, str(BACKEND_DIR))

from app.core import firebase


class FirebaseAppTests(unittest.TestCase):
    def setUp(self):
        firebase._app = None

    def tearDown(self):
        firebase._app = None

    @patch.object(firebase.settings, "FIREBASE_PROJECT_ID", "test-project")
    @patch("app.core.firebase.firebase_admin.initialize_app")
    @patch("app.core.firebase.firebase_admin.get_app")
    @patch("app.core.firebase.credentials.ApplicationDefault")
    def test_initializes_successfully_using_mocked_adc(
        self, mock_adc, mock_get_app, mock_initialize_app
    ):
        mock_get_app.side_effect = ValueError("No default app exists")
        fake_app = SimpleNamespace(name="[DEFAULT]", options={"projectId": "test-project"})
        mock_initialize_app.return_value = fake_app

        app = firebase.get_firebase_app()

        self.assertIs(app, fake_app)
        mock_adc.assert_called_once()
        mock_initialize_app.assert_called_once()
        # options dict is the second positional argument.
        options = mock_initialize_app.call_args.args[1]
        self.assertEqual(options["projectId"], "test-project")

    @patch.object(firebase.settings, "FIREBASE_PROJECT_ID", "test-project")
    @patch("app.core.firebase.firebase_admin.initialize_app")
    @patch("app.core.firebase.firebase_admin.get_app")
    @patch("app.core.firebase.credentials.ApplicationDefault")
    def test_repeated_initialization_does_not_create_duplicate_apps(
        self, mock_adc, mock_get_app, mock_initialize_app
    ):
        mock_get_app.side_effect = ValueError("No default app exists")
        fake_app = SimpleNamespace(name="[DEFAULT]", options={"projectId": "test-project"})
        mock_initialize_app.return_value = fake_app

        first = firebase.get_firebase_app()
        second = firebase.get_firebase_app()

        self.assertIs(first, second)
        mock_initialize_app.assert_called_once()
        mock_adc.assert_called_once()

    @patch.object(firebase.settings, "FIREBASE_PROJECT_ID", "test-project")
    @patch("app.core.firebase.firebase_admin.initialize_app")
    @patch("app.core.firebase.firebase_admin.get_app")
    @patch("app.core.firebase.credentials.ApplicationDefault")
    def test_existing_firebase_app_is_reused(
        self, mock_adc, mock_get_app, mock_initialize_app
    ):
        existing_app = SimpleNamespace(name="[DEFAULT]", options={"projectId": "test-project"})
        mock_get_app.return_value = existing_app

        app = firebase.get_firebase_app()

        self.assertIs(app, existing_app)
        mock_initialize_app.assert_not_called()
        mock_adc.assert_not_called()

    @patch.object(firebase.settings, "FIREBASE_PROJECT_ID", "current-project")
    @patch("app.core.firebase.firebase_admin.initialize_app")
    @patch("app.core.firebase.firebase_admin.get_app")
    @patch("app.core.firebase.credentials.ApplicationDefault")
    def test_existing_firebase_app_with_mismatched_project_id_is_rejected(
        self, mock_adc, mock_get_app, mock_initialize_app
    ):
        # An app already initialized for a *different* project must not be
        # silently reused.
        existing_app = SimpleNamespace(name="[DEFAULT]", options={"projectId": "other-project"})
        mock_get_app.return_value = existing_app

        with self.assertRaises(RuntimeError) as ctx:
            firebase.get_firebase_app()

        self.assertIn("other-project", str(ctx.exception))
        self.assertIn("current-project", str(ctx.exception))
        mock_initialize_app.assert_not_called()
        mock_adc.assert_not_called()

    @patch.object(firebase.settings, "FIREBASE_PROJECT_ID", None)
    @patch("app.core.firebase.firebase_admin.initialize_app")
    @patch("app.core.firebase.firebase_admin.get_app")
    @patch("app.core.firebase.credentials.ApplicationDefault")
    def test_missing_firebase_configuration_is_handled(
        self, mock_adc, mock_get_app, mock_initialize_app
    ):
        mock_get_app.side_effect = ValueError("No default app exists")

        with self.assertRaises(RuntimeError) as ctx:
            firebase.get_firebase_app()

        self.assertIn("FIREBASE_PROJECT_ID", str(ctx.exception))
        mock_initialize_app.assert_not_called()
        mock_adc.assert_not_called()


class NotificationServiceTests(unittest.TestCase):
    def _tokens_query(self, tokens):
        query = MagicMock()
        query.select.return_value.eq.return_value.execute.return_value = SimpleNamespace(
            data=[{"fcm_token": token} for token in tokens]
        )
        return query

    def _mock_batch_response(self, results):
        """Build a BatchResponse with per-token results.

        results: list of (success: bool, exception_or_None)
        """
        responses = []
        for success, exception in results:
            responses.append(SimpleNamespace(success=success, exception=exception))
        return SimpleNamespace(responses=responses)

    def test_handles_unavailable_firebase_credentials(self):
        with (
            patch(
                "app.services.notification_service.get_firebase_app",
                side_effect=RuntimeError("no ADC"),
            ) as _,
            patch("app.services.notification_service.admin_supabase") as mock_sb,
            patch("app.services.notification_service.messaging") as _,
            patch("app.services.notification_service.logger.exception") as mock_error,
        ):
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "title", "body")

        self.assertEqual(
            result,
            {"sent": 0, "failed": 0, "skipped": True, "reason": "firebase_unavailable"},
        )
        mock_sb.table.assert_not_called()
        mock_error.assert_called()

    def test_handles_supabase_token_lookup_failure(self):
        with (
            patch(
                "app.services.notification_service.get_firebase_app",
                return_value=SimpleNamespace(name="[DEFAULT]"),
            ) as _,
            patch("app.services.notification_service.admin_supabase") as mock_sb,
            patch("app.services.notification_service.messaging") as _,
            patch("app.services.notification_service.logger.exception") as mock_error,
        ):
            mock_sb.table.side_effect = Exception("database unavailable")
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "title", "body")

        self.assertEqual(
            result,
            {"sent": 0, "failed": 0, "skipped": True, "reason": "device_lookup_failed"},
        )
        mock_error.assert_called()

    def test_no_registered_devices(self):
        with (
            patch(
                "app.services.notification_service.get_firebase_app",
                return_value=SimpleNamespace(name="[DEFAULT]"),
            ) as _,
            patch("app.services.notification_service.admin_supabase") as mock_sb,
            patch("app.services.notification_service.messaging") as _,
        ):
            mock_sb.table.return_value.select.return_value.eq.return_value.execute.return_value = (
                SimpleNamespace(data=[])
            )
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "title", "body")

        self.assertEqual(
            result,
            {"sent": 0, "failed": 0, "skipped": False, "reason": "no_registered_devices"},
        )

    def test_one_successful_device(self):
        fake_app = SimpleNamespace(name="[DEFAULT]")
        token = "fcm-token-1"

        with (
            patch(
                "app.services.notification_service.get_firebase_app",
                return_value=fake_app,
            ) as _,
            patch("app.services.notification_service.admin_supabase") as mock_sb,
            patch("app.services.notification_service.messaging") as mock_msg,
        ):
            mock_sb.table.side_effect = lambda name: self._tokens_query([token])
            mock_msg.send_each_for_multicast.return_value = self._mock_batch_response(
                [(True, None)]
            )
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "title", "body")

        self.assertEqual(
            result,
            {"sent": 1, "failed": 0, "skipped": False, "reason": None},
        )
        mock_msg.send_each_for_multicast.assert_called_once()
        # Verify data payload is included in the multicast message
        multicast_kwargs = mock_msg.MulticastMessage.call_args.kwargs
        self.assertEqual(multicast_kwargs["data"]["click_action"], "NOTIFICATIONS")
        self.assertEqual(multicast_kwargs["data"]["screen"], "notifications")
        notification_kwargs = mock_msg.Notification.call_args.kwargs
        self.assertEqual(notification_kwargs["title"], "title")
        self.assertEqual(notification_kwargs["body"], "body")

    def test_multicast_message_contains_notification_screen_data(self):
        """Verify that every FCM multicast message carries the click_action
        data payload identifying the Notifications screen destination."""
        fake_app = SimpleNamespace(name="[DEFAULT]")
        tokens = ["fcm-token-1", "fcm-token-2"]

        with (
            patch(
                "app.services.notification_service.get_firebase_app",
                return_value=fake_app,
            ) as _,
            patch("app.services.notification_service.admin_supabase") as mock_sb,
            patch("app.services.notification_service.messaging") as mock_msg,
        ):
            mock_sb.table.side_effect = lambda name: self._tokens_query(tokens)
            mock_msg.send_each_for_multicast.return_value = self._mock_batch_response(
                [(True, None), (True, None)]
            )
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "Test Title", "Test Message")

        self.assertEqual(
            result,
            {"sent": 2, "failed": 0, "skipped": False, "reason": None},
        )
        mock_msg.send_each_for_multicast.assert_called_once()
        multicast_kwargs = mock_msg.MulticastMessage.call_args.kwargs
        self.assertEqual(multicast_kwargs["data"]["click_action"], "NOTIFICATIONS")
        self.assertEqual(multicast_kwargs["data"]["screen"], "notifications")
        notification_kwargs = mock_msg.Notification.call_args.kwargs
        self.assertEqual(notification_kwargs["title"], "Test Title")
        self.assertEqual(notification_kwargs["body"], "Test Message")

    def test_multiple_successful_devices(self):
        fake_app = SimpleNamespace(name="[DEFAULT]")
        tokens = ["fcm-token-1", "fcm-token-2", "fcm-token-3"]

        with (
            patch(
                "app.services.notification_service.get_firebase_app",
                return_value=fake_app,
            ) as _,
            patch("app.services.notification_service.admin_supabase") as mock_sb,
            patch("app.services.notification_service.messaging") as mock_msg,
        ):
            mock_sb.table.side_effect = lambda name: self._tokens_query(tokens)
            mock_msg.send_each_for_multicast.return_value = self._mock_batch_response(
                [(True, None), (True, None), (True, None)]
            )
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "title", "body")

        self.assertEqual(
            result,
            {"sent": 3, "failed": 0, "skipped": False, "reason": None},
        )
        mock_msg.send_each_for_multicast.assert_called_once()

    def test_partial_delivery_failure(self):
        fake_app = SimpleNamespace(name="[DEFAULT]")
        tokens = ["fcm-token-1", "fcm-token-2", "fcm-token-3"]
        from firebase_admin.messaging import UnregisteredError

        with (
            patch(
                "app.services.notification_service.get_firebase_app",
                return_value=fake_app,
            ) as _,
            patch("app.services.notification_service.admin_supabase") as mock_sb,
            patch("app.services.notification_service.messaging") as mock_msg,
        ):
            mock_sb.table.side_effect = lambda name: self._tokens_query(tokens)
            mock_msg.send_each_for_multicast.return_value = self._mock_batch_response(
                [
                    (True, None),
                    (False, UnregisteredError("unregistered")),
                    (False, Exception("transient network error")),
                ]
            )
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "title", "body")

        self.assertEqual(
            result,
            {"sent": 1, "failed": 2, "skipped": False, "reason": None},
        )
        mock_msg.send_each_for_multicast.assert_called_once()

    def test_invalid_token_cleanup(self):
        fake_app = SimpleNamespace(name="[DEFAULT]")
        token = "fcm-token-dead"
        from firebase_admin.messaging import UnregisteredError

        query = MagicMock()
        query.select.return_value.eq.return_value.execute.return_value = SimpleNamespace(
            data=[{"fcm_token": token}]
        )
        query.delete.return_value.eq.return_value.execute.return_value = SimpleNamespace()

        with (
            patch(
                "app.services.notification_service.get_firebase_app",
                return_value=fake_app,
            ) as _,
            patch("app.services.notification_service.admin_supabase") as mock_sb,
            patch("app.services.notification_service.messaging") as mock_msg,
        ):
            mock_sb.table.return_value = query
            mock_msg.send_each_for_multicast.return_value = self._mock_batch_response(
                [(False, UnregisteredError("token dead"))]
            )
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "title", "body")

        self.assertEqual(
            result,
            {"sent": 0, "failed": 1, "skipped": False, "reason": None},
        )
        query.delete.return_value.eq.return_value.execute.assert_called_once()

    def test_transient_failure_without_token_deletion(self):
        fake_app = SimpleNamespace(name="[DEFAULT]")
        token = "fcm-token-transient"

        with (
            patch(
                "app.services.notification_service.get_firebase_app",
                return_value=fake_app,
            ) as _,
            patch("app.services.notification_service.admin_supabase") as mock_sb,
            patch("app.services.notification_service.messaging") as mock_msg,
        ):
            mock_sb.table.side_effect = lambda name: self._tokens_query([token])
            mock_msg.send_each_for_multicast.return_value = self._mock_batch_response(
                [(False, Exception("temporary network error"))]
            )
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "title", "body")

        self.assertEqual(
            result,
            {"sent": 0, "failed": 1, "skipped": False, "reason": None},
        )
        # Token should NOT be deleted for transient failures.
        mock_sb.table.return_value.delete.assert_not_called()

    def test_firebase_unavailable(self):
        with (
            patch(
                "app.services.notification_service.get_firebase_app",
                side_effect=RuntimeError("no ADC"),
            ) as _,
            patch("app.services.notification_service.admin_supabase") as mock_sb,
            patch("app.services.notification_service.logger.exception") as mock_error,
        ):
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "title", "body")

        self.assertEqual(
            result,
            {"sent": 0, "failed": 0, "skipped": True, "reason": "firebase_unavailable"},
        )
        mock_sb.table.assert_not_called()
        mock_error.assert_called()

    def test_cleanup_database_failure(self):
        fake_app = SimpleNamespace(name="[DEFAULT]")
        token = "fcm-token-dead"
        from firebase_admin.messaging import UnregisteredError

        query = MagicMock()
        query.select.return_value.eq.return_value.execute.return_value = SimpleNamespace(
            data=[{"fcm_token": token}]
        )
        # Delete fails with database error.
        query.delete.return_value.eq.return_value.execute.side_effect = Exception(
            "db down"
        )

        with (
            patch(
                "app.services.notification_service.get_firebase_app",
                return_value=fake_app,
            ) as _,
            patch("app.services.notification_service.admin_supabase") as mock_sb,
            patch("app.services.notification_service.messaging") as mock_msg,
            patch("app.services.notification_service.logger.error") as mock_error,
        ):
            mock_sb.table.return_value = query
            mock_msg.send_each_for_multicast.return_value = self._mock_batch_response(
                [(False, UnregisteredError("token dead"))]
            )
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "title", "body")

        # Delivery result still reports the failure even though cleanup failed.
        self.assertEqual(
            result,
            {"sent": 0, "failed": 1, "skipped": False, "reason": None},
        )
        mock_error.assert_called()

    def test_multicast_response_mapping_by_index(self):
        fake_app = SimpleNamespace(name="[DEFAULT]")
        tokens = ["token-a", "token-b", "token-c"]
        from firebase_admin.messaging import UnregisteredError

        query = MagicMock()
        query.select.return_value.eq.return_value.execute.return_value = SimpleNamespace(
            data=[{"fcm_token": t} for t in tokens]
        )
        query.delete.return_value.eq.return_value.execute.return_value = SimpleNamespace()

        with (
            patch(
                "app.services.notification_service.get_firebase_app",
                return_value=fake_app,
            ) as _,
            patch("app.services.notification_service.admin_supabase") as mock_sb,
            patch("app.services.notification_service.messaging") as mock_msg,
        ):
            mock_sb.table.return_value = query
            mock_msg.send_each_for_multicast.return_value = self._mock_batch_response(
                [
                    (True, None),
                    (False, UnregisteredError("dead")),
                    (False, Exception("transient")),
                ]
            )
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "title", "body")

        self.assertEqual(
            result,
            {"sent": 1, "failed": 2, "skipped": False, "reason": None},
        )
        # Token-b (index 1) got UnregisteredError -> should be deleted.
        query.delete.return_value.eq.return_value.execute.assert_called_once()

    # ------------------------------------------------------------------
    # BATCH 10E: FCM delivery diagnostic logging tests
    # ------------------------------------------------------------------

    def test_sdk_exception_logged_after_retries(self):
        """TASK: When send_each_for_multicast raises a non-UnregisteredError
        on every attempt, logger.exception is called with user_id and
        attempt count, and all chunk tokens are counted as failed."""
        fake_app = SimpleNamespace(name="[DEFAULT]")
        token = "fcm-token-1"

        with (
            patch(
                "app.services.notification_service.get_firebase_app",
                return_value=fake_app,
            ) as _,
            patch("app.services.notification_service.admin_supabase") as mock_sb,
            patch("app.services.notification_service.messaging") as mock_msg,
            patch("app.services.notification_service.logger.exception") as mock_log,
        ):
            mock_sb.table.side_effect = lambda name: self._tokens_query([token])
            mock_msg.send_each_for_multicast.side_effect = Exception("network down")
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "title", "body")

        self.assertEqual(
            result,
            {"sent": 0, "failed": 1, "skipped": False, "reason": None},
        )
        # Retried MAX_SEND_RETRIES times
        self.assertEqual(mock_msg.send_each_for_multicast.call_count, 2)
        # logger.exception called once
        mock_log.assert_called_once()
        log_args = mock_log.call_args[0]
        # log_args[0] is the format string, log_args[1:] are the args
        self.assertIn("Multicast send failed", log_args[0])
        self.assertEqual(log_args[1], "user-1")
        self.assertEqual(log_args[2], 2)

    def test_per_token_error_code_logged(self):
        """TASK: Per-token transient failures log exception class name and
        error code, but never the token value."""
        fake_app = SimpleNamespace(name="[DEFAULT]")
        token = "fcm-token-secret"

        class FakeException(Exception):
            code = "sender-id-mismatch"

        with (
            patch(
                "app.services.notification_service.get_firebase_app",
                return_value=fake_app,
            ) as _,
            patch("app.services.notification_service.admin_supabase") as mock_sb,
            patch("app.services.notification_service.messaging") as mock_msg,
            patch("app.services.notification_service.logger.error") as mock_log,
        ):
            mock_sb.table.side_effect = lambda name: self._tokens_query([token])
            mock_msg.send_each_for_multicast.return_value = (
                self._mock_batch_response(
                    [(False, FakeException("mismatch"))]
                )
            )
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "title", "body")

        self.assertEqual(result["failed"], 1)
        mock_log.assert_called_once()
        log_args = mock_log.call_args[0]
        log_message = " ".join(str(a) for a in log_args if isinstance(a, str))
        self.assertIn("FakeException", log_message)
        self.assertIn("sender-id-mismatch", log_message)
        self.assertNotIn(token, log_message)
        self.assertNotIn("fcm-token-secret", log_message)

    def test_retry_behavior_unchanged(self):
        """TASK: Existing retry behavior is preserved - MAX_SEND_RETRIES
        attempts are made before giving up."""
        fake_app = SimpleNamespace(name="[DEFAULT]")
        token = "fcm-token-1"

        with (
            patch(
                "app.services.notification_service.get_firebase_app",
                return_value=fake_app,
            ) as _,
            patch("app.services.notification_service.admin_supabase") as mock_sb,
            patch("app.services.notification_service.messaging") as mock_msg,
            patch("app.services.notification_service.logger.exception") as mock_log,
        ):
            mock_sb.table.side_effect = lambda name: self._tokens_query([token])
            mock_msg.send_each_for_multicast.side_effect = Exception("down")
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "title", "body")

        self.assertEqual(mock_msg.send_each_for_multicast.call_count, 2)
        self.assertEqual(result["failed"], 1)

    def test_invalid_token_cleanup_unchanged(self):
        """TASK: Invalid tokens (UnregisteredError) are still removed from
        Supabase after delivery failures."""
        fake_app = SimpleNamespace(name="[DEFAULT]")
        token = "fcm-token-dead"
        from firebase_admin.messaging import UnregisteredError

        query = MagicMock()
        query.select.return_value.eq.return_value.execute.return_value = SimpleNamespace(
            data=[{"fcm_token": token}]
        )
        query.delete.return_value.eq.return_value.execute.return_value = SimpleNamespace()

        with (
            patch(
                "app.services.notification_service.get_firebase_app",
                return_value=fake_app,
            ) as _,
            patch("app.services.notification_service.admin_supabase") as mock_sb,
            patch("app.services.notification_service.messaging") as mock_msg,
        ):
            mock_sb.table.return_value = query
            mock_msg.send_each_for_multicast.return_value = (
                self._mock_batch_response(
                    [(False, UnregisteredError("token dead"))]
                )
            )
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "title", "body")

        self.assertEqual(
            result,
            {"sent": 0, "failed": 1, "skipped": False, "reason": None},
        )
        query.delete.return_value.eq.return_value.execute.assert_called_once()


if __name__ == "__main__":
    unittest.main()
