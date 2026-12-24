import { useQuery } from "@tanstack/react-query";
import {
  Building2,
  CheckCircle2,
  Clock,
  FileText,
  GraduationCap,
  Layers,
  Radio,
  RefreshCw,
  ShieldAlert,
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
  AdminDashboardStats,
  FacultyDashboardStats,
  HodDashboardStats,
  PrincipalDashboardStats,
  WebRole,
} from "@/types/api";
import {
  EmptyState,
  ErrorState,
  LoadingGrid,
  MetricCard,
  PageHeader,
} from "@/components/shared/StateViews";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";

function getDashboardEndpointLabel(role: WebRole): string {
  return role === "principal" ? "/principal/dashboard" : `/dashboard/${role}`;
}

export function DashboardPage() {
  const { user, webRole } = useAuth();

  if (!user || !webRole) return null;

  return (
    <RoleDashboard
      key={webRole}
      role={webRole}
      fullName={user.full_name}
    />
  );
}

function RoleDashboard({ role, fullName }: { role: WebRole; fullName: string }) {
  const adminQuery = useQuery<AdminDashboardStats>({
    queryKey: ["dashboard", "admin"],
    queryFn: () => endpoints.dashboard.admin(),
    enabled: role === "admin",
  });

  const principalQuery = useQuery<PrincipalDashboardStats>({
    queryKey: ["dashboard", "principal"],
    queryFn: () => endpoints.dashboard.principal(),
    enabled: role === "principal",
  });

  const hodQuery = useQuery<HodDashboardStats>({
    queryKey: ["dashboard", "hod"],
    queryFn: () => endpoints.dashboard.hod(),
    enabled: role === "hod",
  });

  const facultyQuery = useQuery<FacultyDashboardStats>({
    queryKey: ["dashboard", "faculty"],
    queryFn: () => endpoints.dashboard.faculty(),
    enabled: role === "faculty",
  });

  const activeQuery =
    role === "admin"
      ? adminQuery
      : role === "principal"
        ? principalQuery
        : role === "hod"
          ? hodQuery
          : facultyQuery;

  const endpointLabel = getDashboardEndpointLabel(role);

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow={`${formatRoleLabel(role)} Workspace`}
        title={`Welcome, ${fullName}`}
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

      {role === "admin" && adminQuery.data && (
        <AdminDashboardContent stats={adminQuery.data} />
      )}

      {role === "principal" && principalQuery.data && (
        <PrincipalDashboardContent stats={principalQuery.data} />
      )}

      {role === "hod" && hodQuery.data && (
        <HodDashboardContent stats={hodQuery.data} />
      )}

      {role === "faculty" && facultyQuery.data && (
        <FacultyDashboardContent stats={facultyQuery.data} />
      )}
    </div>
  );
}

function AdminDashboardContent({ stats }: { stats: AdminDashboardStats }) {
  return (
    <>
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <MetricCard
          label="Total students"
          value={stats.total_students}
          icon={GraduationCap}
        />
        <MetricCard
          label="Faculty"
          value={stats.total_faculty}
          icon={Users}
          hint={`${stats.total_hods} HODs`}
        />
        <MetricCard
          label="Departments"
          value={stats.total_departments}
          icon={Building2}
        />
        <MetricCard
          label="Currently outside"
          value={stats.currently_outside}
          icon={Radio}
          accentClass="bg-emerald-50 text-emerald-600"
          hint="Active approved permissions"
        />
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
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
        <MetricCard
          label="Expiring soon"
          value={stats.expiring_soon}
          icon={ShieldAlert}
          accentClass="bg-amber-50 text-amber-600"
          hint="Ending within 24 hours"
        />
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        {stats.trends.length > 0 ? (
          <Card>
            <CardHeader>
              <CardTitle>Permission trends</CardTitle>
              <CardDescription>
                Approved, pending, and rejected requests over the last 7 active days.
              </CardDescription>
            </CardHeader>
            <CardContent className="h-72">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={stats.trends}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                  <XAxis dataKey="date" tick={{ fontSize: 12 }} />
                  <YAxis tick={{ fontSize: 12 }} allowDecimals={false} />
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
            title="No permission trends yet"
            description="Permission requests submitted across the institution will populate this chart automatically."
          />
        )}

        {stats.department_breakdown.length > 0 ? (
          <Card>
            <CardHeader>
              <CardTitle>Department analytics</CardTitle>
              <CardDescription>
                Total requests and currently active outside counts by department.
              </CardDescription>
            </CardHeader>
            <CardContent className="h-72">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={stats.department_breakdown}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                  <XAxis dataKey="department" tick={{ fontSize: 12 }} />
                  <YAxis tick={{ fontSize: 12 }} allowDecimals={false} />
                  <Tooltip />
                  <Bar dataKey="requests" fill="#3B82F6" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="outside" fill="#0EA5E9" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </CardContent>
          </Card>
        ) : (
          <EmptyState
            title="No department analytics yet"
            description="Create departments and receive permission requests to populate department analytics."
          />
        )}
      </div>
    </>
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
