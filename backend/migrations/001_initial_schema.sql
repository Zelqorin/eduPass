
-- EduPass: Initial database schema
-- Migration: 001_initial_schema.sql

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 1. Departments
CREATE TABLE public.departments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL UNIQUE,
    code TEXT NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. Academic years
CREATE TABLE public.academic_years (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL UNIQUE,
    start_date DATE,
    end_date DATE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date)
);

-- 3. Sections
CREATE TABLE public.sections (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    department_id UUID NOT NULL REFERENCES public.departments(id),
    academic_year_id UUID NOT NULL REFERENCES public.academic_years(id),
    name TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (department_id, academic_year_id, name)
);

-- 4. User profiles
-- Authentication credentials remain in Supabase Auth.
CREATE TABLE public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    college_id TEXT NOT NULL UNIQUE,
    full_name TEXT NOT NULL,
    role TEXT NOT NULL CHECK (
        role IN ('student', 'faculty', 'hod', 'principal', 'admin')
    ),
    department_id UUID REFERENCES public.departments(id),
    must_change_password BOOLEAN NOT NULL DEFAULT TRUE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 5. Student details
CREATE TABLE public.students (
    profile_id UUID PRIMARY KEY REFERENCES public.profiles(id) ON DELETE CASCADE,
    roll_number TEXT NOT NULL UNIQUE,
    section_id UUID NOT NULL REFERENCES public.sections(id),
    semester SMALLINT CHECK (semester BETWEEN 1 AND 8)
);

-- 6. Faculty details
CREATE TABLE public.faculty_profiles (
    profile_id UUID PRIMARY KEY REFERENCES public.profiles(id) ON DELETE CASCADE,
    employee_id TEXT NOT NULL UNIQUE,
    designation TEXT
);

-- 7. Faculty-section assignments
CREATE TABLE public.faculty_section_assignments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    faculty_id UUID NOT NULL REFERENCES public.faculty_profiles(profile_id) ON DELETE CASCADE,
    section_id UUID NOT NULL REFERENCES public.sections(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (faculty_id, section_id)
);

-- 8. CR assignments
-- A student can have only one CR assignment.
CREATE TABLE public.cr_assignments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    student_id UUID NOT NULL UNIQUE REFERENCES public.students(profile_id) ON DELETE CASCADE,
    section_id UUID NOT NULL REFERENCES public.sections(id) ON DELETE CASCADE,
    assigned_by UUID NOT NULL REFERENCES public.faculty_profiles(profile_id),
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Maximum two CRs per section.
CREATE UNIQUE INDEX one_cr_position_per_student
ON public.cr_assignments(student_id);

CREATE INDEX idx_cr_assignments_section
ON public.cr_assignments(section_id);
