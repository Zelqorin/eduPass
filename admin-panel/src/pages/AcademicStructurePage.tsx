import { useQuery } from "@tanstack/react-query";
import { useAuth } from "@/context/AuthContext";
import { endpoints } from "@/lib/endpoints";
import { Layers, RefreshCw, Users } from "lucide-react";
import { PageHeader, MetricCard, LoadingGrid, ErrorState, EmptyState } from "@/components/shared/StateViews";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";

export function AcademicStructurePage() {
  const { webRole } = useAuth();

  if (webRole !== "admin") return null;

  const query = useQuery({
    queryKey: ["academic-sections"],
    queryFn: endpoints.academic.sections,
  });

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Institution · Academic Structure"
        title="Sections"
        description="View sections organized by department and academic year. Data loaded from GET /api/v1/admin/academic/sections."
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
          title="Unable to load sections"
          message={
            query.error instanceof Error
              ? query.error.message
              : "An unexpected error occurred while loading sections."
          }
          onRetry={() => void query.refetch()}
        />
      )}

      {query.data && (
        <>
          <div className="grid gap-4 sm:grid-cols-3 lg:grid-cols-4">
            <MetricCard label="Total sections" value={query.data.length} icon={Layers} />
            <MetricCard
              label="Departments"
              value={new Set(query.data.map((s) => s.department_id)).size}
              icon={Layers}
              accentClass="bg-purple-50 text-purple-600"
            />
            <MetricCard
              label="Academic years"
              value={new Set(query.data.map((s) => s.academic_year_id)).size}
              icon={Layers}
              accentClass="bg-indigo-50 text-indigo-600"
            />
            <MetricCard
              label="Total students"
              value={query.data.reduce((sum, s) => sum + (s.student_count ?? 0), 0)}
              icon={Users}
            />
          </div>

          <Card>
            <CardHeader>
              <CardTitle>Section list</CardTitle>
              <CardDescription>
                Sections registered in the institution.
              </CardDescription>
            </CardHeader>
            <CardContent>
              {query.data.length === 0 ? (
                <EmptyState
                  title="No sections found"
                  description="Create sections in the backend to see them listed here."
                />
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-sm text-left">
                    <thead>
                      <tr className="border-b border-border text-muted-foreground">
                        <th className="pb-3 font-medium">Section</th>
                        <th className="pb-3 font-medium">Department</th>
                        <th className="pb-3 font-medium">Academic Year</th>
                        <th className="pb-3 font-medium">Students</th>
                        <th className="pb-3 font-medium">CRs</th>
                        <th className="pb-3 font-medium">Created</th>
                      </tr>
                    </thead>
                    <tbody>
                      {query.data.map((section) => (
                        <tr key={section.id} className="border-b border-border">
                          <td className="p-3 font-medium">{section.name}</td>
                          <td className="p-3">{section.department_name ?? "-"}</td>
                          <td className="p-3">{section.academic_year_name ?? "-"}</td>
                          <td className="p-3">{section.student_count ?? "-"}</td>
                          <td className="p-3">{section.cr_count ?? "-"}</td>
                          <td className="p-3 text-muted-foreground">
                            {section.created_at
                              ? new Date(section.created_at).toLocaleDateString()
                              : "-"}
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
