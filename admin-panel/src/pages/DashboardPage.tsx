import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import {
  Activity,
  Building2,
  CalendarDays,
  CheckCircle2,
  Clock,
  FileText,
  GraduationCap,
  Layers,
  Radio,
  RefreshCw,
  Shield,
  Tags,
  TicketCheck,
  UserCheck,
  Users,
  XCircle,
} from "lucide-react";
import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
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
  AdminRecentActivityItem,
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
  const parsed = new Date(`${date}T00:00:00Z`);
  if (Number.isNaN(parsed.getTime())) return date;
  return new Intl.DateTimeFormat(undefined, {
    dateStyle: "full",
    timeZone: "UTC",
  }).format(parsed);
}

function formatActivityTimestamp(timestamp: string) {
  if (!timestamp) return "—";
  const parsed = new Date(timestamp);
  if (Number.isNaN(parsed.getTime())) return "—";
  return new Intl.DateTimeFormat(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(parsed);
}

function AdminDashboard({ fullName }: { fullName: string }) {
  const query = useQuery({
    queryKey: ["dashboard", "admin"],
    queryFn: endpoints.dashboard.admin,
  });
  const summary = query.data;
  const totals = summary?.totals;

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Admin overview"
        title={`Welcome, ${fullName}`}
        description="Institution totals, permission status breakdown, department activity, and recent administrative changes."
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

      {query.isLoading && <LoadingGrid count={4} />}

      {query.isError && (
        <ErrorState
          title="Admin dashboard is unavailable"
          message={
            query.error instanceof Error
              ? query.error.message
              : "Could not load institutional overview metrics."
          }
          onRetry={() => void query.refetch()}
        />
      )}

      {summary && totals && (
        <>
          <div className="flex flex-wrap items-center gap-2 text-sm text-muted-foreground">
            <CalendarDays className="h-4 w-4" />
            <span>{formatReportDate(summary.report_date)}</span>
            <Badge variant="outline">{summary.timezone}</Badge>
          </div>

          <section aria-label="Institution totals" className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <MetricCard
              label="Total students"
              value={totals.students}
              icon={GraduationCap}
            />
            <MetricCard
              label="Total faculty"
              value={totals.faculty}
              icon={Users}
              accentClass="bg-sky-50 text-sky-600"
            />
            <MetricCard
              label="Total HODs"
              value={totals.hods}
              icon={Shield}
              accentClass="bg-indigo-50 text-indigo-600"
            />
            <MetricCard
              label="Departments"
              value={totals.departments}
              icon={Building2}
              accentClass="bg-slate-100 text-slate-700"
            />
          </section>

          <section aria-label="Permission totals" className="grid gap-4 sm:grid-cols-3">
            <MetricCard
              label="Pending permissions"
              value={totals.pending_permissions}
              icon={Clock}
              accentClass="bg-amber-50 text-amber-600"
              hint="All-time pending queue"
            />
            <MetricCard
              label="Approved permissions"
              value={totals.approved_permissions}
              icon={CheckCircle2}
              accentClass="bg-emerald-50 text-emerald-600"
              hint="All-time approved"
            />
            <MetricCard
              label="Rejected permissions"
              value={totals.rejected_permissions}
              icon={XCircle}
              accentClass="bg-red-50 text-red-600"
              hint="All-time rejected"
            />
          </section>

          {summary.departments.length === 0 ? (
            <EmptyState
              title="No departments found"
              description="Department activity will appear once departments are configured."
            />
          ) : (
            <DepartmentActivity departments={summary.departments} />
          )}

          <RecentActivityCard items={summary.recent_activity} />
        </>
      )}
    </div>
  );
}

type ActivityRange = "all" | "today";

function DepartmentActivity({
  departments,
}: {
  departments: AdminDashboardDepartmentSummary[];
}) {
  const [range, setRange] = useState<ActivityRange>("all");
  const [activeDepartmentId, setActiveDepartmentId] = useState(
    departments[0]?.department_id ?? ""
  );
  const activeDepartment =
    departments.find(
      (department) => department.department_id === activeDepartmentId
    ) ?? departments[0];

  const chartData = departments.map((dept) => ({
    department: dept.department_code,
    Pending:
      range === "all" ? dept.total_pending_requests : dept.pending_requests,
    Approved:
      range === "all" ? dept.total_approved_requests : dept.approved_requests,
    Rejected:
      range === "all" ? dept.total_rejected_requests : dept.rejected_requests,
  }));

  const hasChartData = chartData.some(
    (row) => row.Pending > 0 || row.Approved > 0 || row.Rejected > 0
  );

  const activePending = activeDepartment
    ? range === "all"
      ? activeDepartment.total_pending_requests
      : activeDepartment.pending_requests
    : 0;
  const activeApproved = activeDepartment
    ? range === "all"
      ? activeDepartment.total_approved_requests
      : activeDepartment.approved_requests
    : 0;
  const activeRejected = activeDepartment
    ? range === "all"
      ? activeDepartment.total_rejected_requests
      : activeDepartment.rejected_requests
    : 0;

  return (
    <div className="space-y-4">
      <Card className="overflow-hidden">
        <CardHeader className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
          <div>
            <CardTitle>Department-wise activity</CardTitle>
            <CardDescription>
              Pending, approved, and rejected permissions across departments and
              academic years.
            </CardDescription>
          </div>
          <div
            role="group"
            aria-label="Activity time range"
            className="inline-flex rounded-lg border bg-muted/40 p-1"
          >
            <button
              type="button"
              onClick={() => setRange("all")}
              aria-pressed={range === "all"}
              className={`rounded-md px-3 py-1.5 text-xs font-medium transition-colors ${
                range === "all"
                  ? "bg-background text-foreground shadow-sm"
                  : "text-muted-foreground hover:text-foreground"
              }`}
            >
              All time
            </button>
            <button
              type="button"
              onClick={() => setRange("today")}
              aria-pressed={range === "today"}
              className={`rounded-md px-3 py-1.5 text-xs font-medium transition-colors ${
                range === "today"
                  ? "bg-background text-foreground shadow-sm"
                  : "text-muted-foreground hover:text-foreground"
              }`}
            >
              Today
            </button>
          </div>
        </CardHeader>

        <CardContent className="space-y-6">
          {hasChartData ? (
            <div className="h-64 w-full" aria-label="Department permission counts chart">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={chartData}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                  <XAxis dataKey="department" tick={{ fontSize: 12 }} />
                  <YAxis tick={{ fontSize: 12 }} allowDecimals={false} />
                  <Tooltip />
                  <Legend wrapperStyle={{ fontSize: 12 }} />
                  <Bar dataKey="Pending" fill="#F59E0B" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="Approved" fill="#10B981" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="Rejected" fill="#EF4444" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <EmptyState
              title={
                range === "today"
                  ? "No permissions submitted today"
                  : "No permission requests yet"
              }
              description="Department permission totals will populate the chart once requests are submitted."
            />
          )}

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
                    {activeDepartment.department_code} ·{" "}
                    {activeDepartment.student_count} students ·{" "}
                    {activeDepartment.faculty_count} faculty ·{" "}
                    {activeDepartment.hod_count} HOD
                  </p>
                </div>
                <div className="flex flex-wrap gap-2">
                  <Badge className="bg-amber-50 text-amber-700 hover:bg-amber-50">
                    {activePending} pending
                  </Badge>
                  <Badge className="bg-emerald-50 text-emerald-700 hover:bg-emerald-50">
                    {activeApproved} approved
                  </Badge>
                  <Badge className="bg-red-50 text-red-700 hover:bg-red-50">
                    {activeRejected} rejected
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
                  {activeDepartment.academic_years.map((year) => {
                    const pending =
                      range === "all"
                        ? year.total_pending_requests
                        : year.pending_requests;
                    const approved =
                      range === "all"
                        ? year.total_approved_requests
                        : year.approved_requests;
                    const rejected =
                      range === "all"
                        ? year.total_rejected_requests
                        : year.rejected_requests;
                    return (
                      <Card
                        key={year.academic_year_id}
                        className="border-border/80 bg-muted/20"
                      >
                        <CardContent className="space-y-4 p-4">
                          <div className="flex items-center justify-between gap-3">
                            <p className="font-semibold">
                              {year.academic_year_name}
                            </p>
                            <Badge variant="outline">
                              {pending + approved + rejected} total
                            </Badge>
                          </div>
                          <div className="grid grid-cols-3 gap-2">
                            <div className="rounded-lg border border-amber-200/70 bg-amber-50/70 p-2.5">
                              <p className="text-[11px] font-medium text-amber-800">
                                Pending
                              </p>
                              <p className="mt-1 text-xl font-bold text-amber-900">
                                {pending}
                              </p>
                            </div>
                            <div className="rounded-lg border border-emerald-200/70 bg-emerald-50/70 p-2.5">
                              <p className="text-[11px] font-medium text-emerald-800">
                                Approved
                              </p>
                              <p className="mt-1 text-xl font-bold text-emerald-900">
                                {approved}
                              </p>
                            </div>
                            <div className="rounded-lg border border-red-200/70 bg-red-50/70 p-2.5">
                              <p className="text-[11px] font-medium text-red-800">
                                Rejected
                              </p>
                              <p className="mt-1 text-xl font-bold text-red-900">
                                {rejected}
                              </p>
                            </div>
                          </div>
                        </CardContent>
                      </Card>
                    );
                  })}
                </div>
              )}
            </section>
          )}
        </CardContent>
      </Card>
    </div>
  );
}

function getActivityMeta(type: AdminRecentActivityItem["type"]) {
  switch (type) {
    case "student":
      return { icon: GraduationCap, label: "Student", tone: "bg-blue-50 text-blue-600" };
    case "faculty":
      return { icon: Users, label: "Faculty", tone: "bg-sky-50 text-sky-600" };
    case "hod":
      return { icon: Shield, label: "HOD", tone: "bg-indigo-50 text-indigo-600" };
    case "department":
      return { icon: Building2, label: "Department", tone: "bg-slate-100 text-slate-700" };
    case "academic_year":
      return { icon: CalendarDays, label: "Year", tone: "bg-violet-50 text-violet-600" };
    case "section":
      return { icon: Layers, label: "Section", tone: "bg-cyan-50 text-cyan-600" };
    case "faculty_assignment":
      return { icon: UserCheck, label: "Assignment", tone: "bg-emerald-50 text-emerald-600" };
    case "permission_category":
      return { icon: Tags, label: "Category", tone: "bg-amber-50 text-amber-600" };
    default:
      return { icon: Activity, label: "Update", tone: "bg-muted text-muted-foreground" };
  }
}

function RecentActivityCard({ items }: { items: AdminRecentActivityItem[] }) {
  return (
    <Card>
      <CardHeader>
        <CardTitle>Recent administrative activity</CardTitle>
        <CardDescription>
          Latest updates across users, departments, academic structure, faculty
          assignments, and permission categories.
        </CardDescription>
      </CardHeader>
      <CardContent>
        {items.length === 0 ? (
          <EmptyState
            title="No recent activity"
            description="Administrative updates will appear here as records are created or updated."
          />
        ) : (
          <ul className="divide-y">
            {items.map((item) => {
              const meta = getActivityMeta(item.type);
              const Icon = meta.icon;
              return (
                <li
                  key={item.id}
                  className="flex flex-col gap-2 py-3 first:pt-0 last:pb-0 sm:flex-row sm:items-center sm:justify-between"
                >
                  <div className="flex min-w-0 items-start gap-3">
                    <span
                      className={`mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg ${meta.tone}`}
                    >
                      <Icon className="h-4 w-4" aria-hidden="true" />
                    </span>
                    <div className="min-w-0">
                      <p className="truncate text-sm font-medium">
                        {item.title}
                      </p>
                      <p className="truncate text-xs text-muted-foreground">
                        {item.description}
                      </p>
                    </div>
                  </div>
                  <div className="flex shrink-0 items-center gap-2 pl-11 sm:pl-0">
                    <Badge variant="outline">{meta.label}</Badge>
                    {item.status && (
                      <Badge
                        className={
                          item.status === "inactive"
                            ? "bg-red-50 text-red-700 hover:bg-red-50"
                            : "bg-emerald-50 text-emerald-700 hover:bg-emerald-50"
                        }
                      >
                        {item.status}
                      </Badge>
                    )}
                    <span className="text-xs text-muted-foreground">
                      {formatActivityTimestamp(item.timestamp)}
                    </span>
                  </div>
                </li>
              );
            })}
          </ul>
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
