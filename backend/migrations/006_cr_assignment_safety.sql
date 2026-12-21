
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

    IF cr_count >= 2 THEN
        RAISE EXCEPTION 'This section already has two CRs.';
    END IF;

    RETURN NEW;
END;
$$;
