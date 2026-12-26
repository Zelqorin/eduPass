import { useQuery } from "@tanstack/react-query";
import { useAuth } from "@/context/AuthContext";
import { endpoints } from "@/lib/endpoints";
import { Tags, RefreshCw, Users } from "lucide-react";
import { PageHeader, MetricCard, LoadingGrid, ErrorState, EmptyState } from "@/components/shared/StateViews";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";

export function PermissionCategoriesPage() {
  const { webRole } = useAuth();

  if (webRole !== "admin") return null;

  const query = useQuery({
    queryKey: ["permission-types"],
    queryFn: endpoints.workflow.permissionTypes,
  });

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="System · Permission Categories"
        title="Permission Categories"
        description="View and manage permission types and their document requirements. Data loaded from GET /api/v1/admin/permission-types/."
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
          title="Unable to load permission categories"
          message={
            query.error instanceof Error
              ? query.error.message
              : "An unexpected error occurred while loading permission categories."
          }
          onRetry={() => void query.refetch()}
        />
      )}

      {query.data && (
        <>
          <div className="grid gap-4 sm:grid-cols-3 lg:grid-cols-4">
            <MetricCard label="Total categories" value={query.data.length} icon={Tags} />
            <MetricCard
              label="Active categories"
              value={query.data.filter((t) => t.is_active !== false).length}
              icon={Tags}
              accentClass="bg-emerald-50 text-emerald-600"
            />
            <MetricCard
              label="Require document"
              value={query.data.filter((t) => t.requires_document).length}
              icon={Tags}
              accentClass="bg-amber-50 text-amber-600"
            />
            <MetricCard
              label="Pending requests"
              value={query.data.reduce((sum, t) => sum + (t.pending_request_count ?? 0), 0)}
              icon={Users}
            />
          </div>

          <Card>
            <CardHeader>
              <CardTitle>Category list</CardTitle>
              <CardDescription>
                Permission types registered in the institution.
              </CardDescription>
            </CardHeader>
            <CardContent>
              {query.data.length === 0 ? (
                <EmptyState
                  title="No permission categories found"
                  description="Create permission categories in the backend to see them listed here."
                />
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-sm text-left">
                    <thead>
                      <tr className="border-b border-border text-muted-foreground">
                        <th className="pb-3 font-medium">Name</th>
                        <th className="pb-3 font-medium">Code</th>
                        <th className="pb-3 font-medium">Document required</th>
                        <th className="pb-3 font-medium">Status</th>
                        <th className="pb-3 font-medium">Pending requests</th>
                        <th className="pb-3 font-medium">Created</th>
                      </tr>
                    </thead>
                    <tbody>
                      {query.data.map((type) => (
                        <tr key={type.id} className="border-b border-border">
                          <td className="p-3 font-medium">{type.name}</td>
                          <td className="p-3">{type.code}</td>
                          <td className="p-3">
                            <Badge variant={type.requires_document ? "outline" : "secondary"}>
                              {type.requires_document ? "Yes" : "No"}
                            </Badge>
                          </td>
                          <td className="p-3">
                            <Badge variant={type.is_active !== false ? "success" : "outline"}>
                              {type.is_active !== false ? "Active" : "Inactive"}
                            </Badge>
                          </td>
                          <td className="p-3">{type.pending_request_count ?? "-"}</td>
                          <td className="p-3 text-muted-foreground">
                            {new Date(type.created_at).toLocaleDateString()}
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
