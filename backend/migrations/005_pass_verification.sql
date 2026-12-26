
CREATE TABLE public.pass_verification_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pass_id UUID NOT NULL REFERENCES public.digital_passes(id),
    verified_by UUID NOT NULL REFERENCES public.profiles(id),
    action TEXT NOT NULL CHECK (action IN ('exit', 'entry')),
    result TEXT NOT NULL CHECK (result IN ('valid', 'invalid')),
    verified_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_pass_events_pass
ON public.pass_verification_events(pass_id, verified_at DESC);

ALTER TABLE public.pass_verification_events
ENABLE ROW LEVEL SECURITY;
