import { apiRequest } from "@/lib/api-client";
import type {
  AcademicYear,
  AcademicYearInput,
  AdminPendingPermissionRequest,
  AdminStudent,
  AdminDashboardSummary,
  AdminFaculty,
  CurrentlyOutsideRecord,
  AssignFacultyInput,
  BulkImportFacultyPayload,
  BulkImportFacultyResponse,
  BulkImportStudentsPayload,
  BulkImportStudentsResponse,
  ChangeStudentSectionInput,
  CreateFacultyInput,
  CreateFacultyResponse,
  CreateStudentInput,
  CreateStudentResponse,
  Department,
  DepartmentHodCandidate,
  DepartmentInput,
  FacultyAssignmentOptions,
  FacultySectionAssignmentRow,
  LoginRequest,
  LoginResponse,
  NotificationCreateRequest,
  NotificationCreateResponse,
  NotificationListItem,
  PermissionRequestSummary,
  PermissionType,
  PermissionTypeInput,
  PermissionWorkflowDetail,
  PermissionWorkflowStep,
  FacultyDashboardStats,
  HodDashboardStats,
  PrincipalDashboardStats,
  Section,
  SectionInput,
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
    bulkImport: (payload: BulkImportStudentsPayload) =>
      apiRequest<BulkImportStudentsResponse>("/admin/students/bulk-import", {
        method: "POST",
        body: payload,
      }),
    list: (filters: StudentFilter = {}) => {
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
      const query = params.toString();
      return apiRequest<AdminStudent[]>(
        `/admin/students${query ? `?${query}` : ""}`
      );
    },
    update: (studentId: string, payload: UpdateStudentInput) =>
      apiRequest<AdminStudent>(
        `/admin/students/${encodeURIComponent(studentId)}`,
        {
          method: "PUT",
          body: payload,
        }
      ),
    changeSection: (studentId: string, payload: ChangeStudentSectionInput) =>
      apiRequest<AdminStudent>(
        `/admin/students/${encodeURIComponent(studentId)}/section`,
        {
          method: "PATCH",
          body: payload,
        }
      ),
    setStatus: (studentId: string, is_active: boolean) =>
      apiRequest<AdminStudent>(
        `/admin/students/${encodeURIComponent(studentId)}/status`,
        {
          method: "PATCH",
          body: { is_active },
        }
      ),
    delete: (studentId: string) =>
      apiRequest<{ message: string }>(
        `/admin/students/${encodeURIComponent(studentId)}`,
        {
          method: "DELETE",
        }
      ),
  },
  faculty: {
    create: (payload: CreateFacultyInput) =>
      apiRequest<CreateFacultyResponse>("/admin/faculty", {
        method: "POST",
        body: payload,
      }),
    bulkImport: (payload: BulkImportFacultyPayload) =>
      apiRequest<BulkImportFacultyResponse>("/admin/faculty/bulk-import", {
        method: "POST",
        body: payload,
      }),
    list: (filters?: { department_id?: string; role?: "faculty" | "hod" }) => {
      const params = new URLSearchParams();
      if (filters?.department_id) {
        params.set("department_id", filters.department_id);
      }
      if (filters?.role) {
        params.set("role", filters.role);
      }
      const query = params.toString();
      return apiRequest<AdminFaculty[]>(
        `/admin/faculty${query ? `?${query}` : ""}`
      );
    },
    update: (facultyId: string, payload: UpdateFacultyInput) =>
      apiRequest<AdminFaculty>(
        `/admin/faculty/${encodeURIComponent(facultyId)}`,
        {
          method: "PUT",
          body: payload,
        }
      ),
    changeDepartment: (facultyId: string, department_id: string) =>
      apiRequest<AdminFaculty>(
        `/admin/faculty/${encodeURIComponent(facultyId)}/department`,
        {
          method: "PATCH",
          body: { department_id },
        }
      ),
    changeRole: (facultyId: string, role: "faculty" | "hod") =>
      apiRequest<AdminFaculty>(
        `/admin/faculty/${encodeURIComponent(facultyId)}/role`,
        {
          method: "PATCH",
          body: { role },
        }
      ),
    setStatus: (facultyId: string, is_active: boolean) =>
      apiRequest<AdminFaculty>(
        `/admin/faculty/${encodeURIComponent(facultyId)}/status`,
        {
          method: "PATCH",
          body: { is_active },
        }
      ),
    delete: (facultyId: string) =>
      apiRequest<{ message: string }>(
        `/admin/faculty/${encodeURIComponent(facultyId)}`,
        {
          method: "DELETE",
        }
      ),
  },
  facultyAssignments: {
    list: (filters?: {
      department_id?: string;
      academic_year_id?: string;
      status?: "assigned" | "unassigned";
    }) => {
      const params = new URLSearchParams();
      if (filters?.department_id) {
        params.set("department_id", filters.department_id);
      }
      if (filters?.academic_year_id) {
        params.set("academic_year_id", filters.academic_year_id);
      }
      if (filters?.status) {
        params.set("status", filters.status);
      }
      const query = params.toString();
      return apiRequest<FacultySectionAssignmentRow[]>(
        `/faculty/assignments${query ? `?${query}` : ""}`
      );
    },
    options: (
      departmentId: string,
      academicYearId: string,
      sectionId: string
    ) =>
      apiRequest<FacultyAssignmentOptions>(
        `/faculty/assignment-options?department_id=${encodeURIComponent(departmentId)}&academic_year_id=${encodeURIComponent(academicYearId)}&section_id=${encodeURIComponent(sectionId)}`
      ),
    assign: (payload: AssignFacultyInput) =>
      apiRequest<{ message: string }>("/faculty/assign-section", {
        method: "POST",
        body: payload,
      }),
    change: (assignmentId: string, faculty_id: string) =>
      apiRequest<{ message: string }>(
        `/faculty/assignments/${encodeURIComponent(assignmentId)}`,
        {
          method: "PUT",
          body: { faculty_id },
        }
      ),
    revoke: (assignmentId: string) =>
      apiRequest<{ message: string }>(
        `/faculty/unassign-section/${encodeURIComponent(assignmentId)}`,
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
    createAcademicYear: (payload: AcademicYearInput) =>
      apiRequest<AcademicYear>("/admin/academic/academic-years", {
        method: "POST",
        body: payload,
      }),
    updateAcademicYear: (yearId: string, payload: AcademicYearInput) =>
      apiRequest<AcademicYear>(
        `/admin/academic/academic-years/${encodeURIComponent(yearId)}`,
        {
          method: "PUT",
          body: payload,
        }
      ),
    setAcademicYearStatus: (yearId: string, is_active: boolean) =>
      apiRequest<AcademicYear>(
        `/admin/academic/academic-years/${encodeURIComponent(yearId)}/status`,
        {
          method: "PATCH",
          body: { is_active },
        }
      ),
    deleteAcademicYear: (yearId: string) =>
      apiRequest<void>(
        `/admin/academic/academic-years/${encodeURIComponent(yearId)}`,
        {
          method: "DELETE",
        }
      ),
    department: (departmentId: string) =>
      apiRequest<Department>(
        `/admin/academic/departments/${encodeURIComponent(departmentId)}`
      ),
    createDepartment: (payload: DepartmentInput) =>
      apiRequest<Department>("/admin/academic/departments", {
        method: "POST",
        body: payload,
      }),
    updateDepartment: (departmentId: string, payload: DepartmentInput) =>
      apiRequest<Department>(
        `/admin/academic/departments/${encodeURIComponent(departmentId)}`,
        {
          method: "PUT",
          body: payload,
        }
      ),
    setDepartmentStatus: (departmentId: string, is_active: boolean) =>
      apiRequest<Department>(
        `/admin/academic/departments/${encodeURIComponent(departmentId)}/status`,
        {
          method: "PATCH",
          body: { is_active },
        }
      ),
    hodCandidates: (departmentId: string) =>
      apiRequest<DepartmentHodCandidate[]>(
        `/admin/academic/departments/${encodeURIComponent(departmentId)}/hod-candidates`
      ),
    assignHod: (departmentId: string, hod_id: string | null) =>
      apiRequest<Department>(
        `/admin/academic/departments/${encodeURIComponent(departmentId)}/hod`,
        {
          method: "PUT",
          body: { hod_id },
        }
      ),
    deleteDepartment: (departmentId: string) =>
      apiRequest<void>(
        `/admin/academic/departments/${encodeURIComponent(departmentId)}`,
        {
          method: "DELETE",
        }
      ),
    sections: (filters?: {
      department_id?: string;
      academic_year_id?: string;
    }) => {
      const params = new URLSearchParams();
      if (filters?.department_id) {
        params.set("department_id", filters.department_id);
      }
      if (filters?.academic_year_id) {
        params.set("academic_year_id", filters.academic_year_id);
      }
      const query = params.toString();
      return apiRequest<Section[]>(
        `/admin/academic/sections${query ? `?${query}` : ""}`
      );
    },
    createSection: (payload: SectionInput) =>
      apiRequest<Section>("/admin/academic/sections", {
        method: "POST",
        body: payload,
      }),
    updateSection: (sectionId: string, payload: SectionInput) =>
      apiRequest<Section>(
        `/admin/academic/sections/${encodeURIComponent(sectionId)}`,
        {
          method: "PUT",
          body: payload,
        }
      ),
    deleteSection: (sectionId: string) =>
      apiRequest<void>(
        `/admin/academic/sections/${encodeURIComponent(sectionId)}`,
        {
          method: "DELETE",
        }
      ),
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
    permissionTypes: () =>
      apiRequest<PermissionType[]>("/admin/permission-types/"),
    createPermissionType: (payload: PermissionTypeInput) =>
      apiRequest<PermissionType>("/admin/permission-types/", {
        method: "POST",
        body: payload,
      }),
    updatePermissionType: (
      permissionTypeId: string,
      payload: PermissionTypeInput
    ) =>
      apiRequest<PermissionType>(
        `/admin/permission-types/${encodeURIComponent(permissionTypeId)}`,
        {
          method: "PUT",
          body: payload,
        }
      ),
    setPermissionTypeStatus: (permissionTypeId: string, is_active: boolean) =>
      apiRequest<PermissionType>(
        `/admin/permission-types/${encodeURIComponent(permissionTypeId)}/status`,
        {
          method: "PATCH",
          body: { is_active },
        }
      ),
    getWorkflow: (permissionTypeId: string) =>
      apiRequest<PermissionWorkflowDetail>(
        `/admin/permission-types/${encodeURIComponent(permissionTypeId)}/workflow`
      ),
    updateWorkflow: (
      permissionTypeId: string,
      steps: Array<Pick<PermissionWorkflowStep, "step_order" | "approver_role">>
    ) =>
      apiRequest<{ message: string; workflow_steps: PermissionWorkflowStep[] }>(
        `/admin/permission-types/${encodeURIComponent(permissionTypeId)}/workflow`,
        {
          method: "PUT",
          body: { steps },
        }
      ),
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

export type {
  NotificationCreateRequest,
  NotificationCreateResponse,
  NotificationListItem,
};
export type { NotificationAudienceType } from "@/types/api";
export { NOTIFICATION_AUDIENCE_OPTIONS } from "@/types/api";
