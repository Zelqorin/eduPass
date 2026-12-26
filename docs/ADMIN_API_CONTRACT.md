# EduPass Admin Web Platform — Phase 1 API & Architecture Contract

## 1. Repository Status (Verified on `origin/main` at `2ad7acb`)

### Present in repo
- `app/` — Existing Android app (Kotlin + Jetpack Compose). CR limit aligned to **max 2 CRs per section** to match `enforce_max_two_crs()`.
- `backend/migrations/001_initial_schema.sql` — `departments`, `academic_years`, `sections`, `profiles`, `students`, `faculty_profiles`, `faculty_section_assignments`, `cr_assignments`.
- `backend/migrations/002_permission_workflow.sql` — `permission_types`, `permission_workflow_steps`, `permission_requests`, `permission_approvals`, `permission_documents`, `digital_passes`, `notifications`, `device_tokens`, and `enforce_max_two_crs()` trigger.
- `backend/migrations/003_seed_and_security` — Seeds initial permission types/workflow steps, locks section row in `enforce_max_two_crs()`, and enables RLS on 16 tables. *(Note: missing `.sql` extension.)*
- `admin-panel/` — Phase 1 React + TypeScript + Vite + Tailwind CSS + shadcn/ui foundation.

### Missing from this repo (expected from backend branch / owner)
- FastAPI Python source files (`auth.py`, `admin.py`, `academic.py`, `users.py`, `faculty.py`, `student.py`, `approvals.py`, `passes.py`, `notifications.py`, `dashboard.py`, `workflow.py`, `devices.py`).
- SQL migration for `pass_verification_events` (17th table in spec) and `process_permission_approval` RPC.
- Additive migrations for `audit_logs`, workflow versioning/snapshots, notification templates, and bulk import tracking.

## 2. Environment Configuration

Copy `admin-panel/.env.example` to `admin-panel/.env.local` (git-ignored):

```env
VITE_API_BASE_URL=http://10.11.52.155:8000/api/v1
```

Never place Supabase service-role keys or database credentials in `admin-panel/`.

## 3. Endpoints Wired in Phase 1 (`admin-panel/src/lib/endpoints.ts`)

| Module | Method & Path | Status in Spec |
|---|---|---|
| Auth | `POST /auth/login` | Existing |
| Auth | `GET /users/me` | Existing |
| Dashboard | `GET /dashboard/faculty` | Existing |
| Dashboard | `GET /dashboard/hod` | Existing |
| Dashboard | `GET /dashboard/faculty/currently-outside` | Existing |
| Dashboard | `GET /dashboard/admin` | Extension required |
| Dashboard | `GET /dashboard/principal` | Extension required |
| Academic | `GET /admin/academic/departments` | Existing |
| Academic | `GET /admin/academic/sections` | Existing |
| Approvals | `GET /approvals/pending` | Existing |
| Approvals | `POST /approvals/{request_id}/decision` | Existing |
| Workflow | `GET /admin/permission-types/` | Existing |

## 4. Expected Auth Contract

- `POST /api/v1/auth/login` accepts `{ "college_id": string, "password": string }` and returns `{ "access_token": string, "token_type"?: string, "user"?: UserProfile }`.
- `GET /api/v1/users/me` requires `Authorization: Bearer <access_token>` and returns:
  `id`, `college_id`, `full_name`, `role` (`admin | principal | hod | faculty | student`), `department_id`, `department_name?`, `must_change_password`, `is_active`.
- Web login strictly rejects inactive accounts and `student` role accounts. All authorization must also be enforced by FastAPI.
