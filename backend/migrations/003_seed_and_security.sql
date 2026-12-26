
-- EduPass: Initial permission categories and security
-- Migration: 003_seed_and_security.sql

-- 1. Seed initial permission categories
INSERT INTO public.permission_types (code, name)
VALUES
    ('INTERNSHIP', 'Internship'),
    ('OD', 'On-Duty (OD)'),
    ('WORKSHOP_SEMINAR', 'Workshop / Seminar'),
    ('HACKATHON', 'Hackathon'),
    ('MEDICAL_EMERGENCY', 'Medical / Emergency')
ON CONFLICT (code) DO NOTHING;

-- 2. Configure approval sequences
-- Normal: Faculty -> HOD
-- Internship: Faculty -> HOD -> Principal

INSERT INTO public.permission_workflow_steps
    (permission_type_id, step_order, approver_role)
SELECT pt.id, workflow.step_order, workflow.approver_role
FROM (
    VALUES
        ('INTERNSHIP', 1, 'faculty'),
        ('INTERNSHIP', 2, 'hod'),
        ('INTERNSHIP', 3, 'principal'),
        ('OD', 1, 'faculty'),
        ('OD', 2, 'hod'),
        ('WORKSHOP_SEMINAR', 1, 'faculty'),
        ('WORKSHOP_SEMINAR', 2, 'hod'),
        ('HACKATHON', 1, 'faculty'),
        ('HACKATHON', 2, 'hod'),
        ('MEDICAL_EMERGENCY', 1, 'faculty'),
        ('MEDICAL_EMERGENCY', 2, 'hod')
) AS workflow(code, step_order, approver_role)
JOIN public.permission_types pt ON pt.code = workflow.code
ON CONFLICT (permission_type_id, step_order) DO NOTHING;

-- 3. Fix CR limit concurrency.
-- Lock the section row before counting assignments so concurrent
-- assignments cannot exceed the two-CR limit.

CREATE OR REPLACE FUNCTION public.enforce_max_two_crs()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    cr_count INTEGER;
BEGIN
    PERFORM 1
    FROM public.sections
    WHERE id = NEW.section_id
    FOR UPDATE;

    SELECT COUNT(*)
    INTO cr_count
    FROM public.cr_assignments
    WHERE section_id = NEW.section_id
      AND id <> NEW.id;

    IF cr_count >= 2 THEN
        RAISE EXCEPTION 'This section already has two CRs.';
    END IF;

    RETURN NEW;
END;
$$;

-- 4. Enable Row Level Security on all EduPass tables.
-- Policies will be added as the API authorization layer is implemented.

DO $$
DECLARE
    table_record RECORD;
BEGIN
    FOR table_record IN
        SELECT tablename
        FROM pg_tables
        WHERE schemaname = 'public'
          AND tablename IN (
              'departments',
              'academic_years',
              'sections',
              'profiles',
              'students',
              'faculty_profiles',
              'faculty_section_assignments',
              'cr_assignments',
              'permission_types',
              'permission_workflow_steps',
              'permission_requests',
              'permission_approvals',
              'permission_documents',
              'digital_passes',
              'notifications',
              'device_tokens'
          )
    LOOP
        EXECUTE format(
            'ALTER TABLE public.%I ENABLE ROW LEVEL SECURITY',
            table_record.tablename
        );
    END LOOP;
END;
$$;
