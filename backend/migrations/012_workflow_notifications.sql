
-- EduPass: Workflow notification tracking
-- Migration: 012_workflow_notifications.sql
--
-- Additive columns to the notifications table to support workflow-triggered
-- notifications with event identifiers, request linkage, payload data, and
-- approval-stage tracking for reminder deduplication.
-- No existing columns are modified or dropped.

-- 1. event_type: identifies the workflow event that produced the notification.
ALTER TABLE public.notifications
    ADD COLUMN IF NOT EXISTS event_type TEXT;

-- 2. request_id: links the notification to the source permission request.
ALTER TABLE public.notifications
    ADD COLUMN IF NOT EXISTS request_id UUID
        REFERENCES public.permission_requests(id) ON DELETE CASCADE;

-- 3. data: JSONB payload for client-side navigation (request_id, event_type,
--    pass_code, actor name, rejection reason, etc.).
ALTER TABLE public.notifications
    ADD COLUMN IF NOT EXISTS data JSONB NOT NULL DEFAULT '{}'::jsonb;

-- 4. step_order: the approval workflow stage that produced the notification.
--    Required for reminder deduplication: different steps (faculty=1, hod=2,
--    principal=3) generate separate reminders for the same request.
ALTER TABLE public.notifications
    ADD COLUMN IF NOT EXISTS step_order SMALLINT NOT NULL DEFAULT 0;

-- 5. Index for fetching notifications by event + request (used by clients).
CREATE INDEX IF NOT EXISTS idx_notifications_event_request
    ON public.notifications(event_type, request_id)
    WHERE event_type IS NOT NULL AND request_id IS NOT NULL;

-- 6. Unique index for duplicate prevention: one notification per
--    (recipient, event, request, step). step_order ensures that reminders
--    for different approval steps of the same request are treated as distinct
--    notifications, while duplicate reminders for the same step are blocked.
CREATE UNIQUE INDEX IF NOT EXISTS idx_notifications_user_event_request_unique
    ON public.notifications(user_id, event_type, request_id, step_order)
    WHERE event_type IS NOT NULL AND request_id IS NOT NULL;

-- 7. Index for looking up a user's workflow notifications.
CREATE INDEX IF NOT EXISTS idx_notifications_user_event
    ON public.notifications(user_id, event_type, created_at DESC)
    WHERE event_type IS NOT NULL;
