-- EduPass: Add soft activation status and updated_at to departments
-- Migration: 012_department_active_status.sql

ALTER TABLE public.departments
    ADD COLUMN IF NOT EXISTS is_active BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

CREATE INDEX IF NOT EXISTS idx_departments_is_active
    ON public.departments(is_active);

NOTIFY pgrst, 'reload schema';
