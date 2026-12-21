
CREATE OR REPLACE FUNCTION public.update_permission_workflow(
    p_permission_type_id UUID,
    p_steps JSONB
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_step JSONB;
    v_order INTEGER;
    v_role TEXT;
    v_count INTEGER := 0;
BEGIN
    -- Lock permission type while changing its workflow.
    PERFORM 1
    FROM public.permission_types
    WHERE id = p_permission_type_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Permission type not found';
    END IF;

    IF jsonb_typeof(p_steps) <> 'array' THEN
        RAISE EXCEPTION 'Steps must be an array';
    END IF;

    IF jsonb_array_length(p_steps) NOT BETWEEN 2 AND 3 THEN
        RAISE EXCEPTION 'Workflow must have 2 or 3 steps';
    END IF;

    -- Validate the complete workflow before modifying existing data.
    FOR v_step IN SELECT * FROM jsonb_array_elements(p_steps)
    LOOP
        v_order := (v_step->>'step_order')::INTEGER;
        v_role := v_step->>'approver_role';

        IF v_order <> v_count + 1 THEN
            RAISE EXCEPTION 'Step orders must be sequential';
        END IF;

        IF v_role NOT IN ('faculty', 'hod', 'principal') THEN
            RAISE EXCEPTION 'Invalid approver role';
        END IF;

        IF v_count = 0 AND v_role <> 'faculty' THEN
            RAISE EXCEPTION 'Faculty must be first';
        END IF;

        IF v_count = 1 AND v_role <> 'hod' THEN
            RAISE EXCEPTION 'HOD must be second';
        END IF;

        IF v_count = 2 AND v_role <> 'principal' THEN
            RAISE EXCEPTION 'Principal must be third';
        END IF;

        v_count := v_count + 1;
    END LOOP;

    DELETE FROM public.permission_workflow_steps
    WHERE permission_type_id = p_permission_type_id;

    INSERT INTO public.permission_workflow_steps (
        permission_type_id,
        step_order,
        approver_role
    )
    SELECT
        p_permission_type_id,
        (item->>'step_order')::SMALLINT,
        item->>'approver_role'
    FROM jsonb_array_elements(p_steps) AS item;
END;
$$;

REVOKE ALL ON FUNCTION public.update_permission_workflow(UUID, JSONB)
FROM PUBLIC, anon, authenticated;

GRANT EXECUTE ON FUNCTION public.update_permission_workflow(UUID, JSONB)
TO service_role;
