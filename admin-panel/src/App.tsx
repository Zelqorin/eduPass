import { lazy, Suspense } from "react";
import { Navigate, Route, Routes } from "react-router-dom";
import { Toaster } from "sonner";
import { ServerWakeupBanner } from "@/components/ServerWakeupBanner";
import { NAV_ITEMS } from "@/config/navigation";
import { ProtectedRoute } from "@/components/auth/ProtectedRoute";
import { AppShell } from "@/components/layout/AppShell";
import { LoginPage } from "@/pages/LoginPage";
import { ModulePlaceholderPage } from "@/pages/ModulePlaceholderPage";

const AcademicStructurePage = lazy(() =>
  import("@/pages/AcademicStructurePage").then((module) => ({
    default: module.AcademicStructurePage,
  }))
);
const ApprovalWorkflowsPage = lazy(() =>
  import("@/pages/ApprovalWorkflowsPage").then((module) => ({
    default: module.ApprovalWorkflowsPage,
  }))
);
const DashboardPage = lazy(() =>
  import("@/pages/DashboardPage").then((module) => ({
    default: module.DashboardPage,
  }))
);
const DepartmentsPage = lazy(() =>
  import("@/pages/DepartmentsPage").then((module) => ({
    default: module.DepartmentsPage,
  }))
);
const FacultyPage = lazy(() =>
  import("@/pages/FacultyPage").then((module) => ({
    default: module.FacultyPage,
  }))
);
const FacultyAssignmentsPage = lazy(() =>
  import("@/pages/FacultyAssignmentsPage").then((module) => ({
    default: module.FacultyAssignmentsPage,
  }))
);
const PermissionCategoriesPage = lazy(() =>
  import("@/pages/PermissionCategoriesPage").then((module) => ({
    default: module.PermissionCategoriesPage,
  }))
);
const PermissionRequestsPage = lazy(() =>
  import("@/pages/PermissionRequestsPage").then((module) => ({
    default: module.PermissionRequestsPage,
  }))
);
const StudentsPage = lazy(() =>
  import("@/pages/StudentsPage").then((module) => ({
    default: module.StudentsPage,
  }))
);
const NotificationsPageLazy = lazy(() =>
  import("@/pages/NotificationsPage").then((module) => ({
    default: module.NotificationsPage,
  }))
);

export function App() {
  const secondaryItems = NAV_ITEMS.filter((item) => item.id !== "dashboard");

  return (
    <>
      <Suspense
        fallback={
          <div
            role="status"
            className="flex min-h-48 items-center justify-center text-sm text-muted-foreground"
          >
            Loading page...
          </div>
        }
      >
        <Routes>
          <Route path="/login" element={<LoginPage />} />

          <Route
            path="/"
            element={
              <ProtectedRoute>
                <AppShell />
              </ProtectedRoute>
            }
          >
            <Route index element={<Navigate to="/dashboard" replace />} />
            <Route path="dashboard" element={<DashboardPage />} />
            <Route path="notifications" element={<NotificationsPageLazy />} />

            {secondaryItems.map((item) => (
              <Route
                key={item.id}
                path={item.path.replace(/^\/+/, "")}
                element={
                  <ProtectedRoute allowedRoles={item.roles}>
                    {item.id === "departments" ? (
                      <DepartmentsPage />
                    ) : item.id === "academic-structure" ? (
                      <AcademicStructurePage />
                    ) : item.id === "students" ? (
                      <StudentsPage />
                    ) : item.id === "faculty" ? (
                      <FacultyPage />
                    ) : item.id === "faculty-assignments" ? (
                      <FacultyAssignmentsPage />
                    ) : item.id === "permission-categories" ? (
                      <PermissionCategoriesPage />
                    ) : item.id === "workflows" ? (
                      <ApprovalWorkflowsPage />
                    ) : item.id === "requests" ? (
                      <PermissionRequestsPage />
                    ) : (
                      <ModulePlaceholderPage item={item} />
                    )}
                  </ProtectedRoute>
                }
              />
            ))}
          </Route>

          <Route path="*" element={<Navigate to="/dashboard" replace />} />
        </Routes>
      </Suspense>

      <ServerWakeupBanner />
      <Toaster position="top-right" richColors closeButton />
    </>
  );
}
