-- Increase the maximum number of Class Representatives (CRs) per section from 2 to 4.
-- Updates the existing trigger function in place so trg_enforce_max_two_crs continues to enforce the rule.
CREATE OR REPLACE FUNCTION public.enforce_max_two_crs()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    cr_count INTEGER;
BEGIN
    -- Serialize assignments for the same section.
    PERFORM 1
    FROM public.sections
    WHERE id = NEW.section_id
    FOR UPDATE;

    SELECT COUNT(*)
    INTO cr_count
    FROM public.cr_assignments
    WHERE section_id = NEW.section_id
      AND id <> NEW.id;

    IF cr_count >= 4 THEN
        RAISE EXCEPTION 'This section already has four CRs.';
    END IF;

    RETURN NEW;
END;
$$;
