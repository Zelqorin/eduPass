import { useQuery } from "@tanstack/react-query";
import {
  Building2,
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
import type { DashboardStats, WebRole } from "@/types/api";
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

function fetchDashboardForRole(role: WebRole): Promise<DashboardStats> {
  switch (role) {
    case "admin":
      return endpoints.dashboard.admin();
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

  const query = useQuery({
    queryKey: ["dashboard", webRole],
    queryFn: () => fetchDashboardForRole(webRole!),
    enabled: Boolean(webRole),
  });

  if (!user || !webRole) return null;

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
