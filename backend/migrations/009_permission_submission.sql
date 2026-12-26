
CREATE OR REPLACE FUNCTION public.submit_permission_request(
    p_student_id UUID,
    p_permission_type_id UUID,
    p_reason TEXT,
    p_destination TEXT,
    p_organization_name TEXT,
    p_contact_number TEXT,
    p_start_at TIMESTAMPTZ,
    p_end_at TIMESTAMPTZ
)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_section_id UUID;
    v_request_id UUID;
BEGIN
    SELECT section_id
    INTO v_section_id
    FROM public.students
    WHERE profile_id = p_student_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Student record not found';
    END IF;

    IF p_end_at <= p_start_at THEN
        RAISE EXCEPTION 'Invalid permission time range';
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM public.permission_types
        WHERE id = p_permission_type_id
          AND is_active = TRUE
    ) THEN
        RAISE EXCEPTION 'Invalid permission type';
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM public.permission_workflow_steps
        WHERE permission_type_id = p_permission_type_id
          AND step_order = 1
          AND approver_role = 'faculty'
    ) THEN
        RAISE EXCEPTION 'Permission workflow is not configured';
    END IF;

    INSERT INTO public.permission_requests (
        student_id,
        section_id,
        permission_type_id,
        reason,
        destination,
        organization_name,
        contact_number,
        start_at,
        end_at
    )
    VALUES (
        p_student_id,
        v_section_id,
        p_permission_type_id,
        p_reason,
        p_destination,
        p_organization_name,
        p_contact_number,
        p_start_at,
        p_end_at
    )
    RETURNING id INTO v_request_id;

    INSERT INTO public.notifications (user_id, title, message)
    VALUES (
        p_student_id,
        'Permission submitted',
        'Your permission request has been submitted successfully.'
    );

    RETURN v_request_id;
END;
$$;

REVOKE ALL ON FUNCTION public.submit_permission_request(
    UUID, UUID, TEXT, TEXT, TEXT, TEXT, TIMESTAMPTZ, TIMESTAMPTZ
) FROM PUBLIC, anon, authenticated;

GRANT EXECUTE ON FUNCTION public.submit_permission_request(
    UUID, UUID, TEXT, TEXT, TEXT, TEXT, TIMESTAMPTZ, TIMESTAMPTZ
) TO service_role;
