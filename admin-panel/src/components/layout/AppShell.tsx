import { useState } from "react";
import { NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import {
  ChevronLeft,
  ChevronRight,
  LogOut,
  Menu,
  Shield,
  X,
} from "lucide-react";
import { getNavItemsForRole, NAV_SECTIONS } from "@/config/navigation";
import { useAuth } from "@/context/AuthContext";
import { cn, formatRoleLabel, getInitials } from "@/lib/utils";
import { API_BASE_URL } from "@/lib/api-client";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Separator } from "@/components/ui/separator";

export function AppShell() {
  const { user, webRole, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);

  if (!user || !webRole) return null;

  const navItems = getNavItemsForRole(webRole);
  const activeItem = navItems.find((item) =>
    location.pathname.startsWith(item.path)
  );

  const handleSignOut = () => {
    logout();
    navigate("/login", { replace: true });
  };

  const renderSidebarContent = (isMobile = false) => (
    <div className="flex h-full flex-col bg-card">
      {/* Brand header */}
      <div className="flex h-16 items-center justify-between border-b border-border px-4">
        <div className="flex items-center gap-2.5 overflow-hidden">
          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-primary text-primary-foreground shadow-sm">
            <Shield className="h-5 w-5" />
          </div>
          {(!collapsed || isMobile) && (
            <div className="min-w-0">
              <p className="truncate text-sm font-bold text-foreground">
                EduPass
              </p>
              <p className="truncate text-[11px] font-medium text-muted-foreground">
                Admin Platform
              </p>
            </div>
          )}
        </div>
        {isMobile ? (
          <Button
            variant="ghost"
            size="icon"
            onClick={() => setMobileOpen(false)}
            aria-label="Close navigation menu"
          >
            <X className="h-4 w-4" />
          </Button>
        ) : (
          <Button
            variant="ghost"
            size="icon"
            className="hidden lg:inline-flex h-8 w-8"
            onClick={() => setCollapsed((prev) => !prev)}
            aria-label={collapsed ? "Expand sidebar" : "Collapse sidebar"}
          >
            {collapsed ? (
              <ChevronRight className="h-4 w-4" />
            ) : (
              <ChevronLeft className="h-4 w-4" />
            )}
          </Button>
        )}
      </div>

      {/* Role-scoped navigation */}
      <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-5">
        {NAV_SECTIONS.map((section) => {
          const items = navItems.filter((item) => item.section === section);
          if (items.length === 0) return null;
          return (
            <div key={section}>
              {(!collapsed || isMobile) && (
                <p className="mb-2 px-2.5 text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">
                  {section}
                </p>
              )}
              <ul className="space-y-1">
                {items.map((item) => {
                  const Icon = item.icon;
                  return (
                    <li key={item.id}>
                      <NavLink
                        to={item.path}
                        onClick={() => isMobile && setMobileOpen(false)}
                        title={collapsed && !isMobile ? item.label : undefined}
                        className={({ isActive }) =>
                          cn(
                            "flex items-center gap-3 rounded-lg px-2.5 py-2 text-sm font-medium transition-colors",
                            isActive
                              ? "bg-primary/10 text-primary"
                              : "text-muted-foreground hover:bg-muted hover:text-foreground",
                            collapsed && !isMobile && "justify-center px-2"
                          )
                        }
                      >
                        <Icon className="h-4 w-4 shrink-0" />
                        {(!collapsed || isMobile) && (
                          <span className="truncate flex-1">{item.label}</span>
                        )}
                      </NavLink>
                    </li>
                  );
                })}
              </ul>
            </div>
          );
        })}
      </nav>

      <Separator />

      {/* User footer */}
      <div className="p-3">
        <div
          className={cn(
            "flex items-center gap-2.5 rounded-lg p-2",
            collapsed && !isMobile && "justify-center"
          )}
        >
          <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-primary/10 text-xs font-semibold text-primary">
            {getInitials(user.full_name)}
          </div>
          {(!collapsed || isMobile) && (
            <div className="min-w-0 flex-1">
              <p className="truncate text-xs font-semibold text-foreground">
                {user.full_name}
              </p>
              <p className="truncate text-[11px] text-muted-foreground">
                {user.college_id}
              </p>
            </div>
          )}
        </div>
        <Button
          variant="ghost"
          size="sm"
          onClick={handleSignOut}
          className={cn(
            "mt-1 w-full text-red-600 hover:bg-red-50 hover:text-red-700",
            collapsed && !isMobile ? "justify-center px-0" : "justify-start"
          )}
        >
          <LogOut className="h-4 w-4" />
          {(!collapsed || isMobile) && <span>Sign out</span>}
        </Button>
      </div>
    </div>
  );

  return (
    <div className="flex min-h-screen bg-background">
      {/* Desktop sidebar */}
      <aside
        className={cn(
          "hidden lg:block shrink-0 border-r border-border transition-all duration-200",
          collapsed ? "w-[72px]" : "w-64"
        )}
      >
        <div className="sticky top-0 h-screen">{renderSidebarContent(false)}</div>
      </aside>

      {/* Mobile drawer overlay */}
      {mobileOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div
            className="fixed inset-0 bg-slate-900/40"
            onClick={() => setMobileOpen(false)}
          />
          <aside className="relative z-10 w-72 max-w-[85vw] border-r border-border shadow-xl">
            {renderSidebarContent(true)}
          </aside>
        </div>
      )}

      {/* Main content area */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-30 flex h-16 items-center justify-between border-b border-border bg-card/95 px-4 backdrop-blur lg:px-6">
          <div className="flex items-center gap-3 min-w-0">
            <Button
              variant="ghost"
              size="icon"
              className="lg:hidden"
              onClick={() => setMobileOpen(true)}
              aria-label="Open navigation menu"
            >
              <Menu className="h-5 w-5" />
            </Button>
            <div className="min-w-0">
              <h1 className="truncate text-base font-semibold text-foreground">
                {activeItem?.label ?? "EduPass"}
              </h1>
              <p className="hidden truncate text-xs text-muted-foreground sm:block">
                {user.department_name
                  ? `${user.department_name} \u00B7 ${API_BASE_URL}`
                  : API_BASE_URL}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2.5 shrink-0">
            <Badge variant="default">{formatRoleLabel(webRole)}</Badge>
            <Button
              variant="outline"
              size="sm"
              className="hidden sm:inline-flex"
              onClick={handleSignOut}
            >
              <LogOut className="h-3.5 w-3.5" />
              <span>Sign out</span>
            </Button>
          </div>
        </header>

        <main className="flex-1 p-4 lg:p-6">
          <div className="mx-auto max-w-7xl">
            <Outlet />
          </div>
        </main>
      </div>
    </div>
  );
}
