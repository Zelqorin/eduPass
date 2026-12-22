import { Navigate, Route, Routes } from "react-router-dom";
import { Toaster } from "sonner";
import { NAV_ITEMS } from "@/config/navigation";
import { ProtectedRoute } from "@/components/auth/ProtectedRoute";
import { AppShell } from "@/components/layout/AppShell";
import { DashboardPage } from "@/pages/DashboardPage";
import { LoginPage } from "@/pages/LoginPage";
import { ModulePlaceholderPage } from "@/pages/ModulePlaceholderPage";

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

          {secondaryItems.map((item) => (
            <Route
              key={item.id}
              path={item.path.replace(/^\/+/, "")}
              element={
                <ProtectedRoute allowedRoles={item.roles}>
                  <ModulePlaceholderPage item={item} />
                </ProtectedRoute>
              }
            />
          ))}
        </Route>

        <Route path="*" element={<Navigate to="/dashboard" replace />} />
      </Routes>

      <Toaster position="top-right" richColors closeButton />
    </>
  );
}
