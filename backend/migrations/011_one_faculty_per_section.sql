DO $migration$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM public.faculty_section_assignments
        GROUP BY section_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION
            'Cannot enforce one faculty per section: duplicate section assignments already exist. Resolve them before applying this migration.';
    END IF;

    CREATE UNIQUE INDEX IF NOT EXISTS faculty_section_assignments_one_per_section
        ON public.faculty_section_assignments (section_id);
END;
$migration$;
