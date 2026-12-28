
import atexit

import httpx
from supabase import create_client, Client
from supabase.lib.client_options import SyncClientOptions
from app.core.config import settings


# A single, explicitly managed shared HTTP client used by the privileged
# Supabase admin client.  One client is created here (instead of letting each
# sub-client build its own) so connection pooling is bounded across the
# FastAPI threadpool.  httpx.Client is documented as safe to share between
# threads, and the same instance is reused for every request rather than being
# opened and closed per call.
#
# HTTP/2 is disabled deliberately: multiplexing many concurrent threadpool
# requests over a single HTTP/2 connection was the leading suspect for the
# production `httpx.ReadError: [Errno 11] Resource temporarily unavailable`
# seen in Render logs.
_http_client = httpx.Client(
    http2=False,
    limits=httpx.Limits(
        max_connections=60,
        max_keepalive_connections=15,
    ),
    timeout=httpx.Timeout(
        connect=5.0,
        read=20.0,
        write=10.0,
        pool=5.0,
    ),
)

# Close the shared client cleanly on interpreter/shutdown so the connection
# pool is released instead of leaking sockets.  The client is never closed
# between requests.
atexit.register(_http_client.close)


# Privileged backend client.
# Never expose this client or its key to Android.
admin_supabase: Client = create_client(
    settings.SUPABASE_URL,
    settings.SUPABASE_SERVICE_ROLE_KEY,
    options=SyncClientOptions(httpx_client=_http_client),
)


# Authentication client.
auth_supabase: Client = create_client(
    settings.SUPABASE_URL,
    settings.SUPABASE_ANON_KEY,
)
