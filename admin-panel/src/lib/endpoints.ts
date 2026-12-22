import { apiRequest } from "@/lib/api-client";
import type {
  CurrentlyOutsideRecord,
  DashboardStats,
  Department,
  LoginRequest,
  LoginResponse,
  PermissionRequestSummary,
  PermissionType,
  Section,
  UserProfile,
} from "@/types/api";

/**
 * Typed bindings for the existing FastAPI endpoints (Section 6 of spec) plus
 * clearly labeled planned extensions where the backend contract is pending.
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
    faculty: () => apiRequest<DashboardStats>("/dashboard/faculty"),
    hod: () => apiRequest<DashboardStats>("/dashboard/hod"),
    facultyCurrentlyOutside: () =>
      apiRequest<CurrentlyOutsideRecord[]>("/dashboard/faculty/currently-outside"),
    /** Planned backend extension */
    admin: () => apiRequest<DashboardStats>("/dashboard/admin"),
    /** Planned backend extension */
    principal: () => apiRequest<DashboardStats>("/dashboard/principal"),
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
