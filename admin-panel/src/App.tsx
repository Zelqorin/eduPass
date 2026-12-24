import { Navigate, Route, Routes } from "react-router-dom";
import { Toaster } from "sonner";
import { NAV_ITEMS } from "@/config/navigation";
import { ProtectedRoute } from "@/components/auth/ProtectedRoute";
import { AppShell } from "@/components/layout/AppShell";
import { DashboardPage } from "@/pages/DashboardPage";
import { LoginPage } from "@/pages/LoginPage";
import { ModulePlaceholderPage } from "@/pages/ModulePlaceholderPage";
import { DepartmentsPage } from "@/pages/DepartmentsPage";
import { AcademicStructurePage } from "@/pages/AcademicStructurePage";
import { PermissionCategoriesPage } from "@/pages/PermissionCategoriesPage";

export function App() {
  const secondaryItems = NAV_ITEMS.filter((item) => item.id !== "dashboard");

  return (
    <>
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

          {secondaryItems.map((item) => {
            if (item.id === "departments") {
              return (
                <Route
                  key={item.id}
                  path={item.path.replace(/^\/+/, "")}
                  element={
                    <ProtectedRoute allowedRoles={item.roles}>
                      <DepartmentsPage />
                    </ProtectedRoute>
                  }
                />
              );
            }
            if (item.id === "academic") {
              return (
                <Route
                  key={item.id}
                  path={item.path.replace(/^\/+/, "")}
                  element={
                    <ProtectedRoute allowedRoles={item.roles}>
                      <AcademicStructurePage />
                    </ProtectedRoute>
                  }
                />
              );
            }
            if (item.id === "categories") {
              return (
                <Route
                  key={item.id}
                  path={item.path.replace(/^\/+/, "")}
                  element={
                    <ProtectedRoute allowedRoles={item.roles}>
                      <PermissionCategoriesPage />
                    </ProtectedRoute>
                  }
                />
              );
            }
            return (
              <Route
                key={item.id}
                path={item.path.replace(/^\/+/, "")}
                element={
                  <ProtectedRoute allowedRoles={item.roles}>
                    <ModulePlaceholderPage item={item} />
                  </ProtectedRoute>
                }
              />
            );
          })}
        </Route>

        <Route path="*" element={<Navigate to="/dashboard" replace />} />
      </Routes>

      <Toaster position="top-right" richColors closeButton />
    </>
  );
}
