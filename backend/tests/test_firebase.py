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

    def test_handles_unavailable_firebase_credentials(self):
        with (
            patch(
                "app.services.notification_service.get_firebase_app",
                side_effect=RuntimeError("no ADC"),
            ) as _,
            patch("app.services.notification_service.admin_supabase") as mock_sb,
            patch("app.services.notification_service.messaging") as _,
            patch("app.services.notification_service.logger.error") as mock_error,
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
            patch("app.services.notification_service.logger.error") as mock_error,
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

    def test_returns_delivery_summary_and_passes_app(self):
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
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "title", "body")

        self.assertEqual(
            result,
            {"sent": 1, "failed": 0, "skipped": False, "reason": None},
        )
        mock_msg.send.assert_called_once()
        _, send_kwargs = mock_msg.send.call_args
        self.assertEqual(send_kwargs.get("app"), fake_app)

    def test_removes_unregistered_tokens(self):
        from firebase_admin import messaging

        fake_app = SimpleNamespace(name="[DEFAULT]")
        token = "fcm-token-dead"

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
            mock_msg.send.side_effect = messaging.UnregisteredError("token dead")
            from app.services.notification_service import send_push_notification

            result = send_push_notification("user-1", "title", "body")

        self.assertEqual(
            result,
            {"sent": 0, "failed": 1, "skipped": False, "reason": None},
        )
        query.delete.return_value.eq.return_value.execute.assert_called_once()


if __name__ == "__main__":
    unittest.main()
