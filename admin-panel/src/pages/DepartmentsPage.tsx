import { useQuery } from "@tanstack/react-query";
import { useAuth } from "@/context/AuthContext";
import { endpoints } from "@/lib/endpoints";
import { Building2, RefreshCw, Users } from "lucide-react";
import { PageHeader, MetricCard, LoadingGrid, ErrorState, EmptyState } from "@/components/shared/StateViews";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";

export function DepartmentsPage() {
  const { webRole } = useAuth();

  if (webRole !== "admin") return null;

  const query = useQuery({
    queryKey: ["departments"],
    queryFn: endpoints.academic.departments,
  });

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Institution · Departments"
        title="Departments"
        description="View and manage academic departments. Data loaded from GET /api/v1/admin/academic/departments."
        actions={
          <Button
            variant="outline"
            size="sm"
            onClick={() => void query.refetch()}
            disabled={query.isFetching}
          >
            <RefreshCw className={`h-3.5 w-3.5 ${query.isFetching ? "animate-spin" : ""}`} />
            <span>Refresh</span>
          </Button>
        }
      />

      {query.isLoading && <LoadingGrid count={4} />}

      {query.isError && (
        <ErrorState
          title="Unable to load departments"
          message={
            query.error instanceof Error
              ? query.error.message
              : "An unexpected error occurred while loading departments."
          }
          onRetry={() => void query.refetch()}
        />
      )}

      {query.data && (
        <>
          <div className="grid gap-4 sm:grid-cols-3 lg:grid-cols-4">
            <MetricCard label="Total departments" value={query.data.length} icon={Building2} />
            <MetricCard
              label="Active departments"
              value={query.data.filter((d) => d.is_active !== false).length}
              icon={Building2}
              accentClass="bg-emerald-50 text-emerald-600"
            />
            <MetricCard
              label="Total students"
              value={query.data.reduce((sum, d) => sum + (d.student_count ?? 0), 0)}
              icon={Users}
            />
            <MetricCard
              label="Total faculty"
              value={query.data.reduce((sum, d) => sum + (d.faculty_count ?? 0), 0)}
              icon={Users}
              accentClass="bg-blue-50 text-blue-600"
            />
          </div>

          <Card>
            <CardHeader>
              <CardTitle>Department list</CardTitle>
              <CardDescription>
                Departments registered in the institution.
              </CardDescription>
            </CardHeader>
            <CardContent>
              {query.data.length === 0 ? (
                <EmptyState
                  title="No departments found"
                  description="Create departments in the backend to see them listed here."
                />
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-sm text-left">
                    <thead>
                      <tr className="border-b border-border text-muted-foreground">
                        <th className="pb-3 font-medium">Name</th>
                        <th className="pb-3 font-medium">Code</th>
                        <th className="pb-3 font-medium">HOD</th>
                        <th className="pb-3 font-medium">Students</th>
                        <th className="pb-3 font-medium">Faculty</th>
                        <th className="pb-3 font-medium">Status</th>
                        <th className="pb-3 font-medium">Created</th>
                      </tr>
                    </thead>
                    <tbody>
                      {query.data.map((dept) => (
                        <tr key={dept.id} className="border-b border-border">
                          <td className="p-3 font-medium">{dept.name}</td>
                          <td className="p-3">{dept.code}</td>
                          <td className="p-3">{dept.hod_name ?? "-"}</td>
                          <td className="p-3">{dept.student_count ?? "-"}</td>
                          <td className="p-3">{dept.faculty_count ?? "-"}</td>
                          <td className="p-3">
                            <Badge
                              variant={dept.is_active !== false ? "success" : "outline"}
                            >
                              {dept.is_active !== false ? "Active" : "Inactive"}
                            </Badge>
                          </td>
                          <td className="p-3 text-muted-foreground">
                            {new Date(dept.created_at).toLocaleDateString()}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </CardContent>
          </Card>
        </>
      )}
    </div>
  );
}
