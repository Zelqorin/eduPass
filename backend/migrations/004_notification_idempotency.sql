-- EduPass: Notification idempotency keys
-- Migration: 004_notification_idempotency.sql

-- 1. Idempotency keys for notification creation requests
-- Prevents duplicate notifications when clients retry the same request
CREATE TABLE public.notification_idempotency_keys (
    idempotency_key UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    admin_user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    request_hash TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'claimed'
        CHECK (status IN ('claimed', 'in_progress', 'completed', 'failed', 'uncertain')),
    notification_id UUID REFERENCES public.notifications(id) ON DELETE CASCADE,
    sent_count INTEGER NOT NULL DEFAULT 0,
    failed_count INTEGER NOT NULL DEFAULT 0,
    skipped_count INTEGER NOT NULL DEFAULT 0,
    skipped_reason TEXT,
    recipient_count INTEGER NOT NULL DEFAULT 0,
    device_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMPTZ NOT NULL DEFAULT NOW() + INTERVAL '24 hours'
);

-- 2. UNIQUE constraint for atomic claim-and-initialize semantics
-- Only one request per (admin_user_id, idempotency_key) can succeed,
-- which provides the atomic "claim-or-reject" mechanism needed for
-- idempotency under concurrent requests.
CREATE UNIQUE INDEX idx_notification_idempotency_keys_admin_key_unique
    ON public.notification_idempotency_keys(admin_user_id, idempotency_key);

-- 3. Index for fast lookup by admin + key (used by the lookup-before-insert path)
CREATE INDEX idx_notification_idempotency_keys_admin_lookup
    ON public.notification_idempotency_keys(admin_user_id, idempotency_key);

-- 4. Index for cleanup of expired keys
CREATE INDEX idx_notification_idempotency_keys_expires_at
    ON public.notification_idempotency_keys(expires_at);

-- 5. Index for finding in-progress/failed keys older than a threshold
-- (used by cleanup to detect abandoned in-progress requests)
CREATE INDEX idx_notification_idempotency_keys_status_created
    ON public.notification_idempotency_keys(status, created_at);

-- 6. Enable Row Level Security
ALTER TABLE public.notification_idempotency_keys ENABLE ROW LEVEL SECURITY;

-- 7. RLS policies
-- Service role (backend) bypasses RLS by default, so these policies
-- apply to authenticated users with anon/authenticated roles.
-- Admins can manage idempotency keys they created.
CREATE POLICY notification_idempotency_keys_admin_own
    ON public.notification_idempotency_keys
    FOR ALL
    TO authenticated
    USING (admin_user_id = auth.uid())
    WITH CHECK (admin_user_id = auth.uid());

-- 8. Cleanup function for expired idempotency keys
-- Only deletes keys that are completed or failed AND past their expiry.
-- In-progress keys are never deleted by this function, protecting
-- active/in-flight requests from premature removal.
CREATE OR REPLACE FUNCTION public.cleanup_expired_idempotency_keys()
RETURNS INTEGER
LANGUAGE plpgsql
AS $$
DECLARE
    deleted_count INTEGER;
BEGIN
    DELETE FROM public.notification_idempotency_keys
    WHERE expires_at < NOW()
      AND status IN ('completed', 'failed');

    GET DIAGNOSTICS deleted_count = ROW_COUNT;
    RETURN deleted_count;
END;
$$;

-- 9. Cleanup scheduling
-- This function does NOT run automatically. A scheduler (e.g., pg_cron,
-- systemd timer, or application-level cron job) must invoke it
-- periodically. Only keys with status 'completed' or 'failed' past their
-- expires_at are deleted. Keys with status 'in_progress' or 'uncertain'
-- are never deleted by this function, protecting active/in-flight
-- requests from premature removal.
--
-- Example: SELECT public.cleanup_expired_idempotency_keys();
