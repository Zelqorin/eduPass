import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import {
  CalendarDays,
  CheckCircle2,
  Clock,
  FileText,
  Layers,
  Radio,
  RefreshCw,
  TicketCheck,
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
  FacultyDashboardStats,
  HodDashboardStats,
  PrincipalDashboardStats,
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
  const principalQuery = useQuery<PrincipalDashboardStats>({
    queryKey: ["dashboard", "principal"],
    queryFn: endpoints.dashboard.principal,
    enabled: webRole === "principal",
  });
  const hodQuery = useQuery<HodDashboardStats>({
    queryKey: ["dashboard", "hod"],
    queryFn: endpoints.dashboard.hod,
    enabled: webRole === "hod",
  });
  const facultyQuery = useQuery<FacultyDashboardStats>({
    queryKey: ["dashboard", "faculty"],
    queryFn: endpoints.dashboard.faculty,
    enabled: webRole === "faculty",
  });
  const activeQuery =
    webRole === "principal"
      ? principalQuery
      : webRole === "hod"
        ? hodQuery
        : facultyQuery;
  const endpointLabel =
    webRole === "principal" ? "/principal/dashboard" : `/dashboard/${webRole}`;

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
            onClick={() => void activeQuery.refetch()}
            disabled={activeQuery.isFetching}
          >
            <RefreshCw
              className={`h-3.5 w-3.5 ${activeQuery.isFetching ? "animate-spin" : ""}`}
            />
            <span>Refresh</span>
          </Button>
        }
      />

      {activeQuery.isLoading && <LoadingGrid count={4} />}

      {activeQuery.isError && (
        <ErrorState
          title="Backend data unavailable"
          message={
            activeQuery.error instanceof Error
              ? activeQuery.error.message
              : `Could not reach ${endpointLabel}.`
          }
          onRetry={() => void activeQuery.refetch()}
        />
      )}

      {webRole === "principal" && principalQuery.data && (
        <PrincipalDashboardContent stats={principalQuery.data} />
      )}

      {webRole === "hod" && hodQuery.data && (
        <HodDashboardContent stats={hodQuery.data} />
      )}

      {webRole === "faculty" && facultyQuery.data && (
        <FacultyDashboardContent stats={facultyQuery.data} />
      )}
    </div>
  );
}

function PrincipalDashboardContent({ stats }: { stats: PrincipalDashboardStats }) {
  const stageBreakdown = [
    { stage: "Faculty", count: stats.faculty_stage_count },
    { stage: "HOD", count: stats.hod_stage_count },
    { stage: "Principal", count: stats.principal_stage_count },
  ];
  const hasStageData = stageBreakdown.some((item) => item.count > 0);

  return (
    <>
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <MetricCard
          label="Total submitted"
          value={stats.total_submitted}
          icon={FileText}
        />
        <MetricCard
          label="Passes issued"
          value={stats.passes_issued}
          icon={TicketCheck}
          accentClass="bg-emerald-50 text-emerald-600"
          hint={`${stats.issuance_rate_percent}% issuance rate`}
        />
        <MetricCard
          label="Pending Principal"
          value={stats.pending_principal_approvals}
          icon={Clock}
          accentClass="bg-amber-50 text-amber-600"
        />
        <MetricCard
          label="Currently outside"
          value={stats.currently_outside}
          icon={Radio}
          accentClass="bg-emerald-50 text-emerald-600"
        />
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <MetricCard
          label="Approved requests"
          value={stats.total_approved}
          icon={CheckCircle2}
          accentClass="bg-emerald-50 text-emerald-600"
        />
        <MetricCard
          label="Rejected requests"
          value={stats.total_rejected}
          icon={XCircle}
          accentClass="bg-red-50 text-red-600"
        />
        <MetricCard
          label="Awaiting Faculty"
          value={stats.faculty_stage_count}
          icon={Users}
        />
        <MetricCard
          label="Awaiting HOD"
          value={stats.hod_stage_count}
          icon={Layers}
        />
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        {hasStageData ? (
          <Card>
            <CardHeader>
              <CardTitle>Pending requests by stage</CardTitle>
              <CardDescription>
                Current pending workload across Faculty, HOD, and Principal stages.
              </CardDescription>
            </CardHeader>
            <CardContent className="h-72">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={stageBreakdown}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                  <XAxis dataKey="stage" tick={{ fontSize: 12 }} />
                  <YAxis tick={{ fontSize: 12 }} allowDecimals={false} />
                  <Tooltip />
                  <Bar dataKey="count" fill="#3B82F6" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </CardContent>
          </Card>
        ) : (
          <EmptyState
            title="No pending requests by stage"
            description="Pending requests awaiting Faculty, HOD, or Principal review will appear here."
          />
        )}

        {stats.outside_by_section.length > 0 ? (
          <Card>
            <CardHeader>
              <CardTitle>Currently outside by section</CardTitle>
              <CardDescription>
                Active approved permissions grouped by section.
              </CardDescription>
            </CardHeader>
            <CardContent className="h-72">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={stats.outside_by_section}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                  <XAxis dataKey="section" tick={{ fontSize: 12 }} />
                  <YAxis tick={{ fontSize: 12 }} allowDecimals={false} />
                  <Tooltip />
                  <Bar dataKey="count" fill="#0EA5E9" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </CardContent>
          </Card>
        ) : (
          <EmptyState
            title="No students currently outside"
            description="Sections with currently active approved permissions will appear here."
          />
        )}
      </div>
    </>
  );
}

function HodDashboardContent({ stats }: { stats: HodDashboardStats }) {
  return (
    <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
      <MetricCard
        label="Department sections"
        value={stats.department_sections}
        icon={Layers}
      />
      <MetricCard
        label="Pending requests"
        value={stats.pending_requests}
        icon={Clock}
        accentClass="bg-amber-50 text-amber-600"
      />
      <MetricCard
        label="Approved requests"
        value={stats.approved_requests}
        icon={CheckCircle2}
        accentClass="bg-emerald-50 text-emerald-600"
      />
      <MetricCard
        label="Rejected requests"
        value={stats.rejected_requests}
        icon={XCircle}
        accentClass="bg-red-50 text-red-600"
      />
    </div>
  );
}

function FacultyDashboardContent({ stats }: { stats: FacultyDashboardStats }) {
  return (
    <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
      <MetricCard
        label="Assigned sections"
        value={stats.assigned_sections}
        icon={Layers}
      />
      <MetricCard
        label="Pending requests"
        value={stats.pending_requests}
        icon={Clock}
        accentClass="bg-amber-50 text-amber-600"
      />
      <MetricCard
        label="Approved requests"
        value={stats.approved_requests}
        icon={CheckCircle2}
        accentClass="bg-emerald-50 text-emerald-600"
      />
      <MetricCard
        label="Rejected requests"
        value={stats.rejected_requests}
        icon={XCircle}
        accentClass="bg-red-50 text-red-600"
      />
    </div>
  );
}
