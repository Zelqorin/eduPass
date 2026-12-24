import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import {
  Building2,
  CalendarDays,
  CheckCircle2,
  Clock,
  GraduationCap,
  Radio,
  RefreshCw,
  ShieldAlert,
  Users,
  XCircle,
} from "lucide-react";
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { useAuth } from "@/context/AuthContext";
import { endpoints } from "@/lib/endpoints";
import { formatRoleLabel } from "@/lib/utils";
import type {
  AdminDashboardDepartmentSummary,
  DashboardStats,
  UserProfile,
  WebRole,
} from "@/types/api";
import {
  EmptyState,
  ErrorState,
  LoadingGrid,
  MetricCard,
  PageHeader,
} from "@/components/shared/StateViews";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";

function fetchDashboardForRole(
  role: Exclude<WebRole, "admin">
): Promise<DashboardStats> {
  switch (role) {
    case "principal":
      return endpoints.dashboard.principal();
    case "hod":
      return endpoints.dashboard.hod();
    case "faculty":
      return endpoints.dashboard.faculty();
  }
}

export function DashboardPage() {
  const { user, webRole } = useAuth();

  if (!user || !webRole) return null;
  if (webRole === "admin") {
    return <AdminDashboard fullName={user.full_name} />;
  }

  return <RoleDashboard user={user} webRole={webRole} />;
}

function formatReportDate(date: string) {
  return new Intl.DateTimeFormat(undefined, {
    dateStyle: "full",
    timeZone: "UTC",
  }).format(new Date(`${date}T00:00:00Z`));
}

function AdminDashboard({ fullName }: { fullName: string }) {
  const query = useQuery({
    queryKey: ["dashboard", "admin"],
    queryFn: endpoints.dashboard.admin,
  });
  const summary = query.data;

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Admin overview"
        title={`Welcome, ${fullName}`}
        description="Today's permission requests, organized by department and academic year."
        actions={
          <Button
            variant="outline"
            size="sm"
            onClick={() => void query.refetch()}
            disabled={query.isFetching}
          >
            <RefreshCw
              className={`h-3.5 w-3.5 ${
                query.isFetching ? "animate-spin" : ""
              }`}
            />
            <span>Refresh</span>
          </Button>
        }
      />

      {query.isLoading && <LoadingGrid count={2} />}

      {query.isError && (
        <ErrorState
          title="Today's department activity is unavailable"
          message={
            query.error instanceof Error
              ? query.error.message
              : "Could not load today's permission summary."
          }
          onRetry={() => void query.refetch()}
        />
      )}

      {summary && (
        <>
          <div className="flex items-center gap-2 text-sm text-muted-foreground">
            <CalendarDays className="h-4 w-4" />
            <span>{formatReportDate(summary.report_date)}</span>
            <Badge variant="outline">{summary.timezone}</Badge>
            <span>· Requests submitted today</span>
          </div>

          {summary.departments.length === 0 ? (
            <EmptyState
              title="No departments found"
              description="Department summaries will appear when departments are configured."
            />
          ) : (
            <DepartmentActivity departments={summary.departments} />
          )}
        </>
      )}
    </div>
  );
}

function DepartmentActivity({
  departments,
}: {
  departments: AdminDashboardDepartmentSummary[];
}) {
  const [activeDepartmentId, setActiveDepartmentId] = useState(
    departments[0]?.department_id ?? ""
  );
  const activeDepartment =
    departments.find(
      (department) => department.department_id === activeDepartmentId
    ) ?? departments[0];

  return (
    <Card className="overflow-hidden">
      <CardHeader>
        <CardTitle>Department activity</CardTitle>
        <CardDescription>
          Pending and approved requests for each academic year, limited to
          today.
        </CardDescription>
      </CardHeader>
      <CardContent className="space-y-6">
        <div
          role="tablist"
          aria-label="Departments"
          className="flex flex-row flex-wrap gap-2 border-b pb-4"
        >
          {departments.map((department) => {
            const isActive =
              department.department_id === activeDepartment?.department_id;
            return (
              <button
                key={department.department_id}
                id={`department-tab-${department.department_id}`}
                type="button"
                role="tab"
                aria-selected={isActive}
                aria-controls={`department-panel-${department.department_id}`}
                aria-label={`${department.department_name} (${department.department_code})`}
                title={department.department_name}
                onClick={() => setActiveDepartmentId(department.department_id)}
                className={`min-w-24 rounded-lg border px-4 py-2.5 text-center text-sm font-bold tracking-wide transition-colors ${
                  isActive
                    ? "border-primary bg-primary/5 text-primary shadow-sm"
                    : "border-border text-muted-foreground hover:bg-muted hover:text-foreground"
                }`}
              >
                {department.department_code}
              </button>
            );
          })}
        </div>

        {activeDepartment && (
          <section
            id={`department-panel-${activeDepartment.department_id}`}
            role="tabpanel"
            aria-labelledby={`department-tab-${activeDepartment.department_id}`}
            className="space-y-5"
          >
            <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
              <div>
                <h3 className="text-lg font-semibold">
                  {activeDepartment.department_name}
                </h3>
                <p className="text-sm text-muted-foreground">
                  Department code · {activeDepartment.department_code}
                </p>
              </div>
              <div className="flex gap-2">
                <Badge className="bg-amber-50 text-amber-700 hover:bg-amber-50">
                  {activeDepartment.pending_requests} pending
                </Badge>
                <Badge className="bg-emerald-50 text-emerald-700 hover:bg-emerald-50">
                  {activeDepartment.approved_requests} approved
                </Badge>
              </div>
            </div>

            {activeDepartment.academic_years.length === 0 ? (
              <EmptyState
                title="No academic years configured"
                description="Academic-year request counts will appear here once years are configured."
              />
            ) : (
              <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
                {activeDepartment.academic_years.map((year) => (
                  <Card
                    key={year.academic_year_id}
                    className="border-border/80 bg-muted/20"
                  >
                    <CardContent className="space-y-4 p-4">
                      <div className="flex items-center justify-between gap-3">
                        <p className="font-semibold">{year.academic_year_name}</p>
                        <Badge variant="outline">
                          {year.pending_requests + year.approved_requests} total
                        </Badge>
                      </div>
                      <div className="grid grid-cols-2 gap-3">
                        <div className="rounded-lg border border-amber-200/70 bg-amber-50/70 p-3">
                          <p className="text-xs font-medium text-amber-800">
                            Pending
                          </p>
                          <p className="mt-1 text-2xl font-bold text-amber-900">
                            {year.pending_requests}
                          </p>
                        </div>
                        <div className="rounded-lg border border-emerald-200/70 bg-emerald-50/70 p-3">
                          <p className="text-xs font-medium text-emerald-800">
                            Approved
                          </p>
                          <p className="mt-1 text-2xl font-bold text-emerald-900">
                            {year.approved_requests}
                          </p>
                        </div>
                      </div>
                    </CardContent>
                  </Card>
                ))}
              </div>
            )}
          </section>
        )}
      </CardContent>
    </Card>
  );
}

function RoleDashboard({
  user,
  webRole,
}: {
  user: UserProfile;
  webRole: Exclude<WebRole, "admin">;
}) {
  const query = useQuery({
    queryKey: ["dashboard", webRole],
    queryFn: () => fetchDashboardForRole(webRole),
  });

  const stats = query.data;
  const endpointLabel = `/dashboard/${webRole}`;

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow={`${formatRoleLabel(webRole)} Workspace`}
        title={`Welcome, ${user.full_name}`}
        description={`Live metrics loaded directly from ${endpointLabel}.`}
        actions={
          <Button
            variant="outline"
            size="sm"
            onClick={() => void query.refetch()}
            disabled={query.isFetching}
          >
            <RefreshCw
              className={`h-3.5 w-3.5 ${query.isFetching ? "animate-spin" : ""}`}
            />
            <span>Refresh</span>
          </Button>
        }
      />

      {query.isLoading && <LoadingGrid count={4} />}

      {query.isError && (
        <ErrorState
          title="Backend data unavailable"
          message={
            query.error instanceof Error
              ? query.error.message
              : `Could not reach ${endpointLabel}.`
          }
          onRetry={() => void query.refetch()}
        />
      )}

      {stats && (
        <>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <MetricCard
              label="Total students"
              value={stats.total_students ?? "\u2014"}
              icon={GraduationCap}
            />
            <MetricCard
              label="Faculty"
              value={stats.total_faculty ?? "\u2014"}
              icon={Users}
              hint={
                stats.total_hods !== undefined
                  ? `${stats.total_hods} HODs`
                  : undefined
              }
            />
            <MetricCard
              label="Departments"
              value={stats.total_departments ?? "\u2014"}
              icon={Building2}
            />
            <MetricCard
              label="Currently outside"
              value={stats.currently_outside ?? "\u2014"}
              icon={Radio}
              accentClass="bg-emerald-50 text-emerald-600"
              hint="Verified via exit/entry scans"
            />
          </div>

          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <MetricCard
              label="Pending requests"
              value={stats.pending_requests ?? "\u2014"}
              icon={Clock}
              accentClass="bg-amber-50 text-amber-600"
            />
            <MetricCard
              label="Approved requests"
              value={stats.approved_requests ?? "\u2014"}
              icon={CheckCircle2}
              accentClass="bg-emerald-50 text-emerald-600"
            />
            <MetricCard
              label="Rejected requests"
              value={stats.rejected_requests ?? "\u2014"}
              icon={XCircle}
              accentClass="bg-red-50 text-red-600"
            />
            <MetricCard
              label="Expiring soon"
              value={stats.expiring_soon ?? "\u2014"}
              icon={ShieldAlert}
              accentClass="bg-amber-50 text-amber-600"
            />
          </div>

          <div className="grid gap-4 lg:grid-cols-2">
            {stats.trends && stats.trends.length > 0 ? (
              <Card>
                <CardHeader>
                  <CardTitle>Permission trends</CardTitle>
                  <CardDescription>
                    Approved, pending, and rejected requests over time.
                  </CardDescription>
                </CardHeader>
                <CardContent className="h-72">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={stats.trends}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                      <XAxis dataKey="date" tick={{ fontSize: 12 }} />
                      <YAxis tick={{ fontSize: 12 }} />
                      <Tooltip />
                      <Bar dataKey="approved" fill="#10B981" radius={[4, 4, 0, 0]} />
                      <Bar dataKey="pending" fill="#F59E0B" radius={[4, 4, 0, 0]} />
                      <Bar dataKey="rejected" fill="#EF4444" radius={[4, 4, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </CardContent>
              </Card>
            ) : (
              <EmptyState
                title="No trend data returned"
                description="Once the backend populates the trends array for this dashboard endpoint, permission trends will render here."
              />
            )}

            {stats.department_breakdown && stats.department_breakdown.length > 0 ? (
              <Card>
                <CardHeader>
                  <CardTitle>Department analytics</CardTitle>
                  <CardDescription>
                    Requests and verified currently outside counts by department.
                  </CardDescription>
                </CardHeader>
                <CardContent className="h-72">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={stats.department_breakdown}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                      <XAxis dataKey="department" tick={{ fontSize: 12 }} />
                      <YAxis tick={{ fontSize: 12 }} />
                      <Tooltip />
                      <Bar dataKey="requests" fill="#3B82F6" radius={[4, 4, 0, 0]} />
                      <Bar dataKey="outside" fill="#0EA5E9" radius={[4, 4, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </CardContent>
              </Card>
            ) : (
              <EmptyState
                title="No department analytics returned"
                description="Department breakdown charts will appear automatically when returned by the shared FastAPI backend."
              />
            )}
          </div>
        </>
      )}
    </div>
  );
}
