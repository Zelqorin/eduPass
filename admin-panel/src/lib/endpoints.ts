import { apiRequest } from "@/lib/api-client";
import type {
  AcademicYear,
  AdminPendingPermissionRequest,
  AdminStudent,
  AdminDashboardSummary,
  AdminFaculty,
  CurrentlyOutsideRecord,
  AssignFacultyInput,
  CreateStudentInput,
  CreateStudentResponse,
  Department,
  DepartmentInput,
  FacultyAssignmentOptions,
  LoginRequest,
  LoginResponse,
  NotificationCreateRequest,
  NotificationCreateResponse,
  NotificationListItem,
  PermissionRequestSummary,
  PermissionType,
  FacultyDashboardStats,
  HodDashboardStats,
  PrincipalDashboardStats,
  Section,
  StudentFilter,
  UpdateStudentInput,
  UpdateFacultyInput,
  UserProfile,
} from "@/types/api";

/**
 * Typed bindings for the existing FastAPI endpoints (Section 6 of spec).
 */
export const endpoints = {
  auth: {
    login: (payload: LoginRequest) =>
      apiRequest<LoginResponse>("/auth/login", {
        method: "POST",
        body: payload,
        skipAuth: true,
      }),
    me: () => apiRequest<UserProfile>("/users/me"),
  },
  dashboard: {
    admin: () => apiRequest<AdminDashboardSummary>("/dashboard/admin"),
    principal: () => apiRequest<PrincipalDashboardStats>("/principal/dashboard"),
    hod: () => apiRequest<HodDashboardStats>("/dashboard/hod"),
    faculty: () => apiRequest<FacultyDashboardStats>("/dashboard/faculty"),
    facultyCurrentlyOutside: () =>
      apiRequest<CurrentlyOutsideRecord[]>("/dashboard/faculty/currently-outside"),
  },
  students: {
    create: (payload: CreateStudentInput) =>
      apiRequest<CreateStudentResponse>("/admin/students", {
        method: "POST",
        body: payload,
      }),
    list: (filters: StudentFilter) => {
      const params = new URLSearchParams();
      if (filters.department_id) {
        params.set("department_id", filters.department_id);
      }
      if (filters.academic_year_id) {
        params.set("academic_year_id", filters.academic_year_id);
      }
      if (filters.section_id) {
        params.set("section_id", filters.section_id);
      }
      return apiRequest<AdminStudent[]>(`/admin/students?${params.toString()}`);
    },
    update: (studentId: string, payload: UpdateStudentInput) =>
      apiRequest<AdminStudent>(`/admin/students/${studentId}`, {
        method: "PUT",
        body: payload,
      }),
    delete: (studentId: string) =>
      apiRequest<{ message: string }>(`/admin/students/${studentId}`, {
        method: "DELETE",
      }),
  },
  faculty: {
    list: (departmentId: string, role: "faculty" | "hod") =>
      apiRequest<AdminFaculty[]>(
        `/admin/faculty?department_id=${encodeURIComponent(departmentId)}&role=${role}`
      ),
    update: (facultyId: string, payload: UpdateFacultyInput) =>
      apiRequest<AdminFaculty>(`/admin/faculty/${facultyId}`, {
        method: "PUT",
        body: payload,
      }),
    delete: (facultyId: string) =>
      apiRequest<{ message: string }>(`/admin/faculty/${facultyId}`, {
        method: "DELETE",
      }),
  },
  facultyAssignments: {
    options: (
      departmentId: string,
      academicYearId: string,
      sectionId: string
    ) =>
      apiRequest<FacultyAssignmentOptions>(
        `/faculty/assignment-options?department_id=${encodeURIComponent(departmentId)}&academic_year_id=${encodeURIComponent(academicYearId)}&section_id=${encodeURIComponent(sectionId)}`
      ),
    assign: (payload: AssignFacultyInput) =>
      apiRequest<{ message: string }>(
        "/faculty/assign-section",
        { method: "POST", body: payload }
      ),
    revoke: (assignmentId: string) =>
      apiRequest<{ message: string }>(
        `/faculty/unassign-section/${assignmentId}`,
        { method: "DELETE" }
      ),
  },
  permissionRequests: {
    latestPending: () =>
      apiRequest<AdminPendingPermissionRequest[]>(
        "/admin/permission-requests/latest-pending"
      ),
  },
  academic: {
    departments: () => apiRequest<Department[]>("/admin/academic/departments"),
    academicYears: () =>
      apiRequest<AcademicYear[]>("/admin/academic/academic-years"),
    department: (departmentId: string) =>
      apiRequest<Department>(`/admin/academic/departments/${departmentId}`),
    createDepartment: (payload: DepartmentInput) =>
      apiRequest<Department[]>("/admin/academic/departments", {
        method: "POST",
        body: payload,
      }),
    updateDepartment: (departmentId: string, payload: DepartmentInput) =>
      apiRequest<Department>(`/admin/academic/departments/${departmentId}`, {
        method: "PUT",
        body: payload,
      }),
    deleteDepartment: (departmentId: string) =>
      apiRequest<void>(`/admin/academic/departments/${departmentId}`, {
        method: "DELETE",
      }),
    sections: () => apiRequest<Section[]>("/admin/academic/sections"),
  },
  approvals: {
    pending: () => apiRequest<PermissionRequestSummary[]>("/approvals/pending"),
    decide: (requestId: string, decision: "approved" | "rejected", remarks: string) =>
      apiRequest<unknown>(`/approvals/${requestId}/decision`, {
        method: "POST",
        body: { decision, remarks },
      }),
  },
  workflow: {
    permissionTypes: () => apiRequest<PermissionType[]>("/admin/permission-types/"),
  },
  notifications: {
    create: (payload: NotificationCreateRequest) =>
      apiRequest<NotificationCreateResponse>("/admin/notifications", {
        method: "POST",
        body: payload,
      }),
    list: (params?: {
      page?: number;
      page_size?: number;
      search?: string;
    }) => {
      const searchParams = new URLSearchParams();
      if (params?.page) searchParams.set("page", String(params.page));
      if (params?.page_size) searchParams.set("page_size", String(params.page_size));
      if (params?.search) searchParams.set("search", params.search);
      const query = searchParams.toString();
      return apiRequest<NotificationListItem[]>(
        `/admin/notifications${query ? `?${query}` : ""}`
      );
    },
  },
};

export {
  NotificationCreateRequest,
  NotificationCreateResponse,
  NotificationListItem,
};
export type { NotificationAudienceType } from "@/types/api";
export { NOTIFICATION_AUDIENCE_OPTIONS } from "@/types/api";
