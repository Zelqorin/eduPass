
-- EduPass: Scheduled notifications and working hours configuration
-- Migration: 014_scheduled_notifications.sql
--
-- Adds infrastructure for scheduled (time-based) notifications:
--   - Institution working hours configuration
--   - Institution holidays
--
-- The scheduled_notifications tracking table has been removed: the
-- notifications table (with event_type, request_id, step_order added by
-- migration 012) already provides the tracking and deduplication needed
-- by the scheduler service. A separate table would be redundant persistence.
--
-- step_order is added to notifications by migration 012; this migration no
-- longer adds it to avoid redundancy.
--
-- No existing tables or columns are modified or dropped.
-- No data is deleted or modified.
-- This migration must NOT be applied directly to production; it is applied
-- through the standard deployment pipeline.

-- ---------------------------------------------------------------------------
-- 1. Institution working hours configuration
--    Defines working days and hours for working-hour-based reminders.
--    If no rows are present, the application uses a safe default strategy
--    (Monday-Friday 09:00-17:00, no holidays) and requires administrative
--    configuration to override.
-- ---------------------------------------------------------------------------
CREATE TABLE public.institution_working_hours (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    day_of_week SMALLINT NOT NULL CHECK (day_of_week BETWEEN 0 AND 6),
    -- 0 = Sunday, 1 = Monday, ..., 6 = Saturday
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    is_working_day BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (day_of_week)
);

-- ---------------------------------------------------------------------------
-- 2. Institution holidays
--    Dates on which no working hours accumulate, regardless of day of week.
-- ---------------------------------------------------------------------------
CREATE TABLE public.institution_holidays (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    holiday_date DATE NOT NULL UNIQUE,
    name TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
