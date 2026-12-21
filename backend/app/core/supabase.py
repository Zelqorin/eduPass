
from supabase import create_client, Client
from app.core.config import settings


# Privileged backend client.
# Never expose this client or its key to Android.
admin_supabase: Client = create_client(
    settings.SUPABASE_URL,
    settings.SUPABASE_SERVICE_ROLE_KEY,
)


# Authentication client.
auth_supabase: Client = create_client(
    settings.SUPABASE_URL,
    settings.SUPABASE_ANON_KEY,
)
