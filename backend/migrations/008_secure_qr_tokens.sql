
-- EduPass: Secure QR token rotation

CREATE OR REPLACE FUNCTION public.rotate_pass_qr_token(
    p_request_id UUID,
    p_student_id UUID
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_pass RECORD;
    v_token TEXT;
    v_hash TEXT;
BEGIN
    SELECT dp.id, dp.valid_from, dp.valid_until, dp.is_revoked,
           pr.status, pr.student_id
    INTO v_pass
    FROM public.digital_passes dp
    JOIN public.permission_requests pr ON pr.id = dp.request_id
    WHERE dp.request_id = p_request_id
    FOR UPDATE OF dp;

    IF NOT FOUND OR v_pass.student_id <> p_student_id THEN
        RAISE EXCEPTION 'Pass not found';
    END IF;

    IF v_pass.status <> 'approved' OR v_pass.is_revoked THEN
        RAISE EXCEPTION 'Pass is not active';
    END IF;

    IF NOW() > v_pass.valid_until THEN
        RAISE EXCEPTION 'Pass has expired';
    END IF;

    v_token := encode(extensions.gen_random_bytes(32), 'hex');
    v_hash := encode(extensions.digest(v_token, 'sha256'), 'hex');

    UPDATE public.digital_passes
    SET qr_token_hash = v_hash
    WHERE request_id = p_request_id;

    RETURN jsonb_build_object(
        'qr_token', v_token,
        'valid_from', v_pass.valid_from,
        'valid_until', v_pass.valid_until
    );
END;
$$;

REVOKE ALL ON FUNCTION public.rotate_pass_qr_token(UUID, UUID)
FROM PUBLIC, anon, authenticated;

GRANT EXECUTE ON FUNCTION public.rotate_pass_qr_token(UUID, UUID)
TO service_role;
