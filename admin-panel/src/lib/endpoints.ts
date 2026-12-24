import { apiRequest } from "@/lib/api-client";
import type {
  AdminDashboardStats,
  CurrentlyOutsideRecord,
  Department,
  FacultyDashboardStats,
  HodDashboardStats,
  LoginRequest,
  LoginResponse,
  PermissionRequestSummary,
  PermissionType,
  PrincipalDashboardStats,
  Section,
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
    admin: () => apiRequest<AdminDashboardStats>("/dashboard/admin"),
    principal: () => apiRequest<PrincipalDashboardStats>("/principal/dashboard"),
    hod: () => apiRequest<HodDashboardStats>("/dashboard/hod"),
    faculty: () => apiRequest<FacultyDashboardStats>("/dashboard/faculty"),
    facultyCurrentlyOutside: () =>
      apiRequest<CurrentlyOutsideRecord[]>("/dashboard/faculty/currently-outside"),
  },
  academic: {
    departments: () => apiRequest<Department[]>("/admin/academic/departments"),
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
};
