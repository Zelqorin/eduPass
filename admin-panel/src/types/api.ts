/**
 * Shared TypeScript contracts aligned with the existing Supabase migrations
 * (`backend/migrations/001..003`) and the EduPass FastAPI spec (Section 6).
 */

export type UserRole = "admin" | "principal" | "hod" | "faculty" | "student";

/** Roles allowed to sign into the EduPass Admin Web Platform. */
export type WebRole = Exclude<UserRole, "student">;

export const ALLOWED_WEB_ROLES: readonly WebRole[] = [
  "admin",
  "principal",
  "hod",
  "faculty",
];

export type PermissionStatus =
  | "pending"
  | "approved"
  | "rejected"
  | "cancelled"
  | "completed"
  | "expired";

export interface UserProfile {
  id: string;
  college_id: string;
  full_name: string;
  role: UserRole;
  department_id: string | null;
  department_name?: string | null;
  must_change_password: boolean;
  is_active: boolean;
  created_at?: string;
  updated_at?: string;
}

export interface LoginRequest {
  college_id: string;
  password: string;
}

export interface LoginResponse {
  access_token: string;
  token_type?: string;
  user?: UserProfile;
}

export interface Department {
  id: string;
  name: string;
  code: string;
  hod_id?: string | null;
  hod_name?: string | null;
  hod_college_id?: string | null;
  is_active: boolean;
  student_count?: number;
  faculty_count?: number;
  created_at: string;
  updated_at?: string;
}

export interface DepartmentHodCandidate {
  id: string;
  college_id: string;
  full_name: string;
  role: "faculty" | "hod";
  employee_id: string | null;
  designation: string | null;
}

export type DepartmentInput = Pick<Department, "name" | "code">;

export interface AcademicYear {
  id: string;
  name: string;
  start_date: string | null;
  end_date: string | null;
  is_active: boolean;
  section_count?: number;
  created_at: string;
}

export interface AcademicYearSectionInput {
  department_id: string;
  name: string;
}

export interface AcademicYearInput {
  name: string;
  start_date: string | null;
  end_date: string | null;
  is_active: boolean;
  sections?: AcademicYearSectionInput[];
}

export interface Section {
  id: string;
  department_id: string;
  department_name?: string;
  academic_year_id: string;
  academic_year_name?: string;
  name: string;
  student_count?: number;
  cr_count?: number;
  created_at?: string;
}

export interface SectionInput {
  name: string;
  department_id: string;
  academic_year_id: string;
}

export interface AdminStudent {
  student_id: string;
  college_id: string;
  full_name: string;
  is_active: boolean;
  roll_number: string;
  section_id: string;
  section_name: string;
  department_id: string;
  department_name: string;
  academic_year_id: string;
  academic_year_name: string;
  semester: number | null;
}

export interface FacultyAssignedSection {
  assignment_id: string;
  section_id: string;
  section_name: string;
  academic_year_id: string;
  academic_year_name: string;
}

export interface AdminFaculty {
  faculty_id: string;
  college_id: string;
  full_name: string;
  role: "faculty" | "hod";
  employee_id: string | null;
  designation: string | null;
  is_active: boolean;
  department_id: string;
  department_name: string | null;
  assigned_sections?: FacultyAssignedSection[];
}

export interface CreateFacultyInput {
  college_id?: string;
  full_name: string;
  password: string;
  role: "faculty" | "hod";
  department_id: string;
  employee_id: string;
  designation: string | null;
}

export interface CreateFacultyResponse {
  message: string;
  faculty_id: string;
}

export interface BulkImportFacultyPayload {
  filename: string;
  content_base64: string;
}

export interface BulkImportFacultyResultRow {
  row_number: number;
  employee_id: string;
  full_name: string;
  status: "created" | "error";
  message: string;
}

export interface BulkImportFacultyResponse {
  total: number;
  created: number;
  failed: number;
  results: BulkImportFacultyResultRow[];
}

export interface UpdateFacultyInput {
  full_name: string;
  employee_id: string | null;
  designation: string | null;
  is_active: boolean;
  department_id?: string | null;
}

export interface SectionFacultyAssignment extends AdminFaculty {
  assignment_id: string;
}

export interface FacultySectionAssignmentRow {
  section_id: string;
  section_name: string;
  department_id: string;
  department_name: string;
  department_code: string;
  academic_year_id: string;
  academic_year_name: string;
  academic_year_is_active: boolean;
  assignment_id: string | null;
  faculty_id: string | null;
  faculty_name: string | null;
  faculty_college_id: string | null;
  employee_id: string | null;
  designation: string | null;
  faculty_is_active: boolean | null;
  assignment_status: "assigned" | "unassigned";
}

export interface FacultyAssignmentOptions {
  unassigned_faculty: AdminFaculty[];
  assigned_faculty: SectionFacultyAssignment[];
}

export interface AssignFacultyInput {
  faculty_id: string;
  academic_year_id: string;
  section_id: string;
}

export interface StudentFilter {
  department_id?: string;
  academic_year_id?: string;
  section_id?: string;
}

export interface ChangeStudentSectionInput {
  section_id: string;
  semester: number | null;
}

export type UpdateStudentInput = Pick<
  AdminStudent,
  "full_name" | "roll_number" | "section_id" | "semester" | "is_active"
>;

export interface CreateStudentInput {
  college_id?: string;
  full_name: string;
  password: string;
  roll_number: string;
  section_id: string;
  semester: number | null;
}

export interface CreateStudentResponse {
  message: string;
  student_id: string;
}

export interface BulkImportStudentsPayload {
  filename: string;
  content_base64: string;
}

export interface BulkImportStudentResultRow {
  row_number: number;
  roll_number: string;
  full_name: string;
  status: "created" | "error";
  message: string;
}

export interface BulkImportStudentsResponse {
  total: number;
  created: number;
  failed: number;
  results: BulkImportStudentResultRow[];
}

export interface PermissionType {
  id: string;
  code: string;
  name: string;
  description: string | null;
  requires_document: boolean;
  is_active: boolean;
  workflow_steps?: PermissionWorkflowStep[];
  pending_request_count?: number;
  created_at: string;
}

export interface PermissionTypeInput {
  code: string;
  name: string;
  description: string | null;
  requires_document: boolean;
  is_active: boolean;
}

export interface PermissionWorkflowStep {
  id?: string;
  permission_type_id?: string;
  step_order: number;
  approver_role: "faculty" | "hod" | "principal";
}

export interface PermissionWorkflowDetail extends PermissionType {
  pending_by_stage: Record<string, number>;
}

export interface PermissionRequestSummary {
  id: string;
  student_id: string;
  student_name?: string;
  roll_number?: string;
  department_name?: string;
  section_name?: string;
  permission_type_name?: string;
  reason: string;
  destination: string | null;
  organization_name: string | null;
  start_at: string;
  end_at: string;
  status: PermissionStatus;
  current_step_order: number;
  created_at: string;
}

export interface AdminPendingPermissionRequest {
  id: string;
  student_id: string;
  student_name: string;
  roll_number: string;
  semester: number | null;
  department_name: string;
  department_code: string;
  section_name: string;
  academic_year: string;
  permission_type_name: string;
  reason: string;
  destination: string | null;
  start_at: string;
  end_at: string;
  status: "pending";
  submitted_at: string;
}

export interface CurrentlyOutsideRecord {
  request_id: string;
  student_id: string;
  student_name: string;
  roll_number: string;
  department_name: string;
  section_name: string;
  permission_type: string;
  destination: string | null;
  valid_from: string;
  valid_until: string;
  exited_at?: string | null;
  entered_at?: string | null;
  is_expired?: boolean;
}

export interface AdminDashboardTotals {
  students: number;
  faculty: number;
  hods: number;
  departments: number;
  pending_permissions: number;
  approved_permissions: number;
  rejected_permissions: number;
}

export interface AdminDashboardYearSummary {
  academic_year_id: string;
  academic_year_name: string;
  pending_requests: number;
  approved_requests: number;
  rejected_requests: number;
  total_pending_requests: number;
  total_approved_requests: number;
  total_rejected_requests: number;
}

export interface AdminDashboardDepartmentSummary {
  department_id: string;
  department_name: string;
  department_code: string;
  student_count: number;
  faculty_count: number;
  hod_count: number;
  pending_requests: number;
  approved_requests: number;
  rejected_requests: number;
  total_pending_requests: number;
  total_approved_requests: number;
  total_rejected_requests: number;
  academic_years: AdminDashboardYearSummary[];
}

export interface AdminDashboardSummary {
  report_date: string;
  timezone: string;
  totals: AdminDashboardTotals;
  departments: AdminDashboardDepartmentSummary[];
}

export interface FacultyDashboardStats {
  assigned_sections: number;
  pending_requests: number;
  approved_requests: number;
  rejected_requests: number;
}

export interface HodDashboardStats {
  department_sections: number;
  pending_requests: number;
  approved_requests: number;
  rejected_requests: number;
}

export interface PrincipalSectionCount {
  section: string;
  count: number;
}

export interface PrincipalDashboardStats {
  total_submitted: number;
  passes_issued: number;
  issuance_rate_percent: number;
  pending_principal_approvals: number;
  total_approved: number;
  total_rejected: number;
  currently_outside: number;
  faculty_stage_count: number;
  hod_stage_count: number;
  principal_stage_count: number;
  outside_by_section: PrincipalSectionCount[];
  attention_requests: PermissionRequestSummary[];
}

export interface ApiErrorShape {
  detail?: string | Array<{ msg?: string; loc?: Array<string | number> }>;
  message?: string;
}

// ---------------------------------------------------------------------------
// Notification management types
// ---------------------------------------------------------------------------

export type NotificationAudienceType =
  | "all_students"
  | "faculty"
  | "department"
  | "academic_year"
  | "section"
  | "individual_user";

export interface NotificationAudienceOption {
  value: NotificationAudienceType;
  label: string;
  requiresValue: boolean;
  valuePlaceholder: string;
}

export const NOTIFICATION_AUDIENCE_OPTIONS: readonly NotificationAudienceOption[] = [
  {
    value: "all_students",
    label: "All Students",
    requiresValue: false,
    valuePlaceholder: "",
  },
  {
    value: "faculty",
    label: "Faculty & HODs",
    requiresValue: false,
    valuePlaceholder: "",
  },
  {
    value: "department",
    label: "Specific Department",
    requiresValue: true,
    valuePlaceholder: "Select department",
  },
  {
    value: "academic_year",
    label: "Academic Year",
    requiresValue: true,
    valuePlaceholder: "Select academic year",
  },
  {
    value: "section",
    label: "Specific Section",
    requiresValue: true,
    valuePlaceholder: "Select section",
  },
  {
    value: "individual_user",
    label: "Individual User",
    requiresValue: true,
    valuePlaceholder: "Enter user ID",
  },
] as const;

export interface NotificationCreateRequest {
  title: string;
  message: string;
  audience_type: NotificationAudienceType;
  audience_value: string | null;
  idempotency_key: string;
}

export interface NotificationCreateResponse {
  id: string;
  sent: number;
  failed: number;
  skipped: boolean;
  reason: string | null;
  recipient_count: number;
  device_count: number;
}

export interface NotificationListItem {
  id: string;
  user_id: string;
  user_name: string | null;
  user_role: string | null;
  title: string;
  message: string;
  is_read: boolean;
  created_at: string;
}

export interface NotificationDeliverySummary {
  sent: number;
  failed: number;
  skipped: boolean;
  reason: string | null;
  recipient_count: number;
}
