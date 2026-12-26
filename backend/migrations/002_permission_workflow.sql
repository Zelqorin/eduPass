
-- EduPass: Permission workflow
-- Migration: 002_permission_workflow.sql

-- 1. Permission categories (managed by Admin)
CREATE TABLE public.permission_types (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    description TEXT,
    requires_document BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. Configurable approval sequence per permission type
CREATE TABLE public.permission_workflow_steps (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    permission_type_id UUID NOT NULL
        REFERENCES public.permission_types(id) ON DELETE CASCADE,
    step_order SMALLINT NOT NULL CHECK (step_order > 0),
    approver_role TEXT NOT NULL CHECK (
        approver_role IN ('faculty', 'hod', 'principal')
    ),
    UNIQUE (permission_type_id, step_order),
    UNIQUE (permission_type_id, approver_role)
);

-- 3. Permission requests
CREATE TABLE public.permission_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    student_id UUID NOT NULL REFERENCES public.students(profile_id),
    permission_type_id UUID NOT NULL REFERENCES public.permission_types(id),
    section_id UUID NOT NULL REFERENCES public.sections(id),

    reason TEXT NOT NULL,
    destination TEXT,
    organization_name TEXT,
    contact_number TEXT,

    start_at TIMESTAMPTZ NOT NULL,
    end_at TIMESTAMPTZ NOT NULL,

    status TEXT NOT NULL DEFAULT 'pending'
        CHECK (status IN (
            'pending', 'approved', 'rejected',
            'cancelled', 'completed', 'expired'
        )),

    current_step_order SMALLINT NOT NULL DEFAULT 1,
    submitted_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CHECK (end_at > start_at)
);

CREATE INDEX idx_permission_requests_student
ON public.permission_requests(student_id, created_at DESC);

CREATE INDEX idx_permission_requests_section_status
ON public.permission_requests(section_id, status);

-- 4. Approval decisions
CREATE TABLE public.permission_approvals (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    request_id UUID NOT NULL
        REFERENCES public.permission_requests(id) ON DELETE CASCADE,

    step_order SMALLINT NOT NULL,
    approver_id UUID NOT NULL REFERENCES public.profiles(id),

    decision TEXT NOT NULL
        CHECK (decision IN ('approved', 'rejected')),

    remarks TEXT,
    decided_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    UNIQUE (request_id, step_order)
);

CREATE INDEX idx_permission_approvals_approver
ON public.permission_approvals(approver_id, decided_at DESC);

-- 5. Supporting documents
CREATE TABLE public.permission_documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    request_id UUID NOT NULL
        REFERENCES public.permission_requests(id) ON DELETE CASCADE,

    storage_path TEXT NOT NULL,
    file_name TEXT NOT NULL,
    uploaded_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 6. Digital passes
CREATE TABLE public.digital_passes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    request_id UUID NOT NULL UNIQUE
        REFERENCES public.permission_requests(id) ON DELETE CASCADE,

    pass_code TEXT NOT NULL UNIQUE,
    qr_token_hash TEXT NOT NULL UNIQUE,

    valid_from TIMESTAMPTZ NOT NULL,
    valid_until TIMESTAMPTZ NOT NULL,

    is_revoked BOOLEAN NOT NULL DEFAULT FALSE,
    issued_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CHECK (valid_until > valid_from)
);

-- 7. Notifications
CREATE TABLE public.notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,

    title TEXT NOT NULL,
    message TEXT NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_user
ON public.notifications(user_id, created_at DESC);

-- 8. Registered devices for push notifications
CREATE TABLE public.device_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,

    fcm_token TEXT NOT NULL UNIQUE,
    device_type TEXT NOT NULL DEFAULT 'android'
        CHECK (device_type IN ('android', 'web')),

    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 9. Enforce a maximum of two CRs per section.
CREATE OR REPLACE FUNCTION public.enforce_max_two_crs()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF (
        SELECT COUNT(*)
        FROM public.cr_assignments
        WHERE section_id = NEW.section_id
          AND id <> NEW.id
    ) >= 2 THEN
        RAISE EXCEPTION 'This section already has two CRs.';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_enforce_max_two_crs
BEFORE INSERT OR UPDATE OF section_id
ON public.cr_assignments
FOR EACH ROW
EXECUTE FUNCTION public.enforce_max_two_crs();
