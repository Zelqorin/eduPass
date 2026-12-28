-- EduPass: Revoke CR assignment on student deactivation or section transfer
-- Migration: 013_student_lifecycle_safety.sql

CREATE OR REPLACE FUNCTION public.update_student_details(
    p_student_id UUID,
    p_full_name TEXT,
    p_roll_number TEXT,
    p_section_id UUID,
    p_semester SMALLINT,
    p_is_active BOOLEAN
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_old_section_id UUID;
    v_student JSONB;
BEGIN
    SELECT section_id
    INTO v_old_section_id
    FROM public.students
    WHERE profile_id = p_student_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Student not found' USING ERRCODE = 'P0002';
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM public.sections
        WHERE id = p_section_id
    ) THEN
        RAISE EXCEPTION 'Section not found' USING ERRCODE = '23503';
    END IF;

    UPDATE public.students
    SET roll_number = p_roll_number,
        section_id = p_section_id,
        semester = p_semester
    WHERE profile_id = p_student_id;

    -- Revoke CR privileges if deactivated or transferred to another section
    -- instead of silently carrying CR authority across sections.
    IF (NOT p_is_active) OR (v_old_section_id IS DISTINCT FROM p_section_id) THEN
        DELETE FROM public.cr_assignments
        WHERE student_id = p_student_id;
    END IF;

    UPDATE public.profiles
    SET full_name = p_full_name,
        department_id = (
            SELECT department_id
            FROM public.sections
            WHERE id = p_section_id
        ),
        is_active = p_is_active,
        updated_at = NOW()
    WHERE id = p_student_id
      AND role = 'student';

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Student profile not found' USING ERRCODE = 'P0002';
    END IF;

    SELECT jsonb_build_object(
        'student_id', st.profile_id,
        'college_id', p.college_id,
        'full_name', p.full_name,
        'is_active', p.is_active,
        'roll_number', st.roll_number,
        'section_id', sec.id,
        'section_name', sec.name,
        'department_id', dept.id,
        'department_name', dept.name,
        'academic_year_id', ay.id,
        'academic_year_name', ay.name,
        'semester', st.semester
    )
    INTO v_student
    FROM public.students AS st
    JOIN public.profiles AS p ON p.id = st.profile_id
    JOIN public.sections AS sec ON sec.id = st.section_id
    JOIN public.departments AS dept ON dept.id = sec.department_id
    JOIN public.academic_years AS ay ON ay.id = sec.academic_year_id
    WHERE st.profile_id = p_student_id;

    RETURN v_student;
END;
$$;

REVOKE ALL ON FUNCTION public.update_student_details(
    UUID, TEXT, TEXT, UUID, SMALLINT, BOOLEAN
) FROM PUBLIC, anon, authenticated;

GRANT EXECUTE ON FUNCTION public.update_student_details(
    UUID, TEXT, TEXT, UUID, SMALLINT, BOOLEAN
) TO service_role;

NOTIFY pgrst, 'reload schema';
