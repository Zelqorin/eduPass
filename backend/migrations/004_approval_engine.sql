
-- EduPass: Atomic approval engine

CREATE OR REPLACE FUNCTION public.process_permission_approval(
    p_request_id UUID,
    p_actor_id UUID,
    p_decision TEXT,
    p_remarks TEXT DEFAULT NULL
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_request RECORD;
    v_step RECORD;
    v_actor RECORD;
    v_student_department UUID;
    v_next_step SMALLINT;
    v_next_role TEXT;
    v_raw_token TEXT;
    v_pass_code TEXT;
BEGIN
    IF p_decision NOT IN ('approved', 'rejected') THEN
        RAISE EXCEPTION 'Invalid decision';
    END IF;

    -- Lock request to prevent concurrent decisions.
    SELECT *
    INTO v_request
    FROM public.permission_requests
    WHERE id = p_request_id
    FOR UPDATE;

    IF NOT FOUND OR v_request.status <> 'pending' THEN
        RAISE EXCEPTION 'Request not found or no longer pending';
    END IF;

    SELECT *
    INTO v_step
    FROM public.permission_workflow_steps
    WHERE permission_type_id = v_request.permission_type_id
      AND step_order = v_request.current_step_order;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Invalid approval workflow';
    END IF;

    SELECT *
    INTO v_actor
    FROM public.profiles
    WHERE id = p_actor_id
      AND is_active = TRUE;

    IF NOT FOUND OR v_actor.role <> v_step.approver_role THEN
        RAISE EXCEPTION 'You are not authorized for this approval stage';
    END IF;

    -- Faculty must be assigned to this request's section.
    IF v_actor.role = 'faculty' AND NOT EXISTS (
        SELECT 1
        FROM public.faculty_section_assignments
        WHERE faculty_id = p_actor_id
          AND section_id = v_request.section_id
    ) THEN
        RAISE EXCEPTION 'Faculty is not assigned to this section';
    END IF;

    -- HOD must belong to the student's department.
    IF v_actor.role = 'hod' THEN
        SELECT department_id
        INTO v_student_department
        FROM public.sections
        WHERE id = v_request.section_id;

        IF v_actor.department_id IS DISTINCT FROM v_student_department THEN
            RAISE EXCEPTION 'HOD does not belong to this department';
        END IF;
    END IF;

    INSERT INTO public.permission_approvals (
        request_id,
        step_order,
        approver_id,
        decision,
        remarks
    )
    VALUES (
        p_request_id,
        v_request.current_step_order,
        p_actor_id,
        p_decision,
        p_remarks
    );

    IF p_decision = 'rejected' THEN
        UPDATE public.permission_requests
        SET status = 'rejected'
        WHERE id = p_request_id;

        INSERT INTO public.notifications (user_id, title, message)
        VALUES (
            v_request.student_id,
            'Permission rejected',
            'Your permission request has been rejected. Check the request for its status.'
        );

        RETURN jsonb_build_object('status', 'rejected');
    END IF;

    SELECT step_order, approver_role
    INTO v_next_step, v_next_role
    FROM public.permission_workflow_steps
    WHERE permission_type_id = v_request.permission_type_id
      AND step_order > v_request.current_step_order
    ORDER BY step_order
    LIMIT 1;

    
    IF FOUND THEN
        UPDATE public.permission_requests
        SET current_step_order = v_next_step
        WHERE id = p_request_id;

        INSERT INTO public.notifications (user_id, title, message)
        VALUES (
            v_request.student_id,
            'Approval progress updated',
            'Your request has moved to the next approval stage: '
                || upper(v_next_role) || '.'
        );

        RETURN jsonb_build_object(
            'status', 'pending',
            'next_approver', v_next_role
        );
    END IF;


    -- All approval stages completed.
    UPDATE public.permission_requests
    SET status = 'approved'
    WHERE id = p_request_id;

    -- Generate a one-time QR token and store only its hash.
    v_raw_token := encode(extensions.gen_random_bytes(32), 'hex');
    v_pass_code := upper(substr(replace(gen_random_uuid()::text, '-', ''), 1, 12));

    INSERT INTO public.digital_passes (
        request_id,
        pass_code,
        qr_token_hash,
        valid_from,
        valid_until
    )
    VALUES (
        p_request_id,
        v_pass_code,
        encode(extensions.digest(v_raw_token, 'sha256'), 'hex'),
        v_request.start_at,
        v_request.end_at
    );

    INSERT INTO public.notifications (user_id, title, message)
    VALUES (
        v_request.student_id,
        'Permission approved',
        'Your permission request has been fully approved. Your digital pass is ready.'
    );

    RETURN jsonb_build_object(
        'status', 'approved',
        'pass_code', v_pass_code,
        'qr_token', v_raw_token
    );
END;
$$;

REVOKE ALL ON FUNCTION public.process_permission_approval(UUID, UUID, TEXT, TEXT)
FROM PUBLIC, anon, authenticated;

GRANT EXECUTE ON FUNCTION public.process_permission_approval(UUID, UUID, TEXT, TEXT)
TO service_role;
