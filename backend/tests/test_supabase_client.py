import sys
import unittest
from pathlib import Path
from unittest.mock import patch

BACKEND_DIR = Path(__file__).resolve().parents[1]
if str(BACKEND_DIR) not in sys.path:
    sys.path.insert(0, str(BACKEND_DIR))

import httpx  # noqa: E402
from supabase import Client  # noqa: E402

from app.core.supabase import admin_supabase, auth_supabase, _http_client  # noqa: E402


class SupabaseClientTests(unittest.TestCase):
    """Focused tests for the shared Supabase HTTP client (Batch 8C/8D)."""

    def test_admin_supabase_is_initialized(self):
        self.assertIsInstance(admin_supabase, Client)

    def test_auth_supabase_is_initialized(self):
        self.assertIsInstance(auth_supabase, Client)

    def test_shared_http_client_is_configured_via_supported_interface(self):
        # One explicitly managed shared httpx.Client, passed through the
        # supported SyncClientOptions interface.
        self.assertIsInstance(_http_client, httpx.Client)
        self.assertIs(admin_supabase.options.httpx_client, _http_client)

    def test_single_shared_client_not_multiple_clients(self):
        # The PostgREST (REST) sub-client reuses the same single httpx client,
        # confirming we are not creating a new client per sub-client.
        self.assertIs(admin_supabase.postgrest.session, _http_client)

    def test_http_client_options(self):
        c = _http_client

        # HTTP/2 disabled for this controlled test (avoids multiplexing
        # contention across the FastAPI threadpool).
        self.assertFalse(c._transport._pool._http2)

        # Bounded connection pooling suitable for the FastAPI threadpool and
        # Render Free service limits.
        self.assertEqual(c._transport._pool._max_connections, 60)
        self.assertEqual(c._transport._pool._max_keepalive_connections, 15)

        # Explicit per-phase timeouts so a stalled Supabase call fails fast.
        self.assertEqual(c.timeout.connect, 5.0)
        self.assertEqual(c.timeout.read, 20.0)
        self.assertEqual(c.timeout.write, 10.0)
        self.assertEqual(c.timeout.pool, 5.0)

    def test_router_imports_admin_supabase_remains_compatible(self):
        # Existing routers import admin_supabase from app.core.supabase and
        # tests patch the router-level name. That interface is preserved.
        import app.routers.faculty  # noqa: F401
        import app.routers.dashboard  # noqa: F401
        import app.routers.approvals  # noqa: F401
        self.assertTrue(hasattr(app.routers.faculty, "admin_supabase"))
        self.assertTrue(hasattr(app.routers.dashboard, "admin_supabase"))
        self.assertTrue(hasattr(app.routers.approvals, "admin_supabase"))

    @patch("app.routers.faculty.admin_supabase")
    def test_mock_based_router_tests_still_work(self, mock_supabase):
        # Mirror the existing test pattern: patching the router-level
        # admin_supabase must still be possible after our change.
        import app.routers.faculty  # noqa: F401

        from types import SimpleNamespace

        self.assertIs(mock_supabase, app.routers.faculty.admin_supabase)
        query = mock_supabase.table.return_value
        query.select.return_value.eq.return_value.in_.return_value.order.return_value.execute.return_value = (
            SimpleNamespace(data=[])
        )


if __name__ == "__main__":
    unittest.main()
