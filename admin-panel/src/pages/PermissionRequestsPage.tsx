import { useQuery } from "@tanstack/react-query";
import { RefreshCw } from "lucide-react";
import { endpoints } from "@/lib/endpoints";
import {
  EmptyState,
  ErrorState,
  LoadingGrid,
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

function formatTimestamp(value: string) {
  return new Intl.DateTimeFormat(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(new Date(value));
}

export function PermissionRequestsPage() {
  const query = useQuery({
    queryKey: ["admin-latest-pending-permission-requests"],
    queryFn: endpoints.permissionRequests.latestPending,
  });
  const requests = query.data ?? [];

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Operations"
        title="Permission Requests"
        description="A read-only view of the 10 most recently submitted pending requests across the institution."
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

      <Card>
        <CardHeader className="flex-row items-center justify-between gap-3">
          <div className="space-y-1.5">
            <CardTitle>Latest pending requests</CardTitle>
            <CardDescription>
              Sorted newest first by submission time. This page does not change
              request status.
            </CardDescription>
          </div>
          <Badge variant="secondary">
            {query.data ? `${requests.length} of 10` : "—"}
          </Badge>
        </CardHeader>
      </Card>

      {query.isLoading && <LoadingGrid count={4} />}

      {query.isError && (
        <ErrorState
          title="Permission requests could not be loaded"
          message={
            query.error instanceof Error
              ? query.error.message
              : "The latest pending request endpoint could not be reached."
          }
          onRetry={() => void query.refetch()}
        />
      )}

      {query.data && requests.length === 0 && (
        <EmptyState
          title="No pending permission requests"
          description="There are no pending requests to display right now."
        />
      )}

      {requests.length > 0 && (
        <Card className="overflow-hidden">
          <CardContent className="p-0">
            <div
              className="overflow-x-auto"
              role="region"
              aria-label="Latest pending permission requests"
              tabIndex={0}
            >
              <table className="w-full min-w-[1900px] text-left text-sm">
                <caption className="sr-only">
                  The 10 latest pending permission requests
                </caption>
                <thead className="bg-muted/70 text-xs uppercase tracking-wide text-muted-foreground">
                  <tr>
                    <th scope="col" className="px-4 py-3 font-semibold">
                      Request ID
                    </th>
                    <th scope="col" className="px-4 py-3 font-semibold">
                      Student ID
                    </th>
                    <th scope="col" className="px-4 py-3 font-semibold">
                      Student
                    </th>
                    <th scope="col" className="px-4 py-3 font-semibold">
                      Roll number
                    </th>
                    <th scope="col" className="px-4 py-3 font-semibold">
                      Semester
                    </th>
                    <th scope="col" className="px-4 py-3 font-semibold">
                      Department
                    </th>
                    <th scope="col" className="px-4 py-3 font-semibold">
                      Dept. code
                    </th>
                    <th scope="col" className="px-4 py-3 font-semibold">
                      Academic year
                    </th>
                    <th scope="col" className="px-4 py-3 font-semibold">
                      Section
                    </th>
                    <th scope="col" className="px-4 py-3 font-semibold">
                      Permission type
                    </th>
                    <th scope="col" className="px-4 py-3 font-semibold">
                      Reason
                    </th>
                    <th scope="col" className="px-4 py-3 font-semibold">
                      Destination
                    </th>
                    <th scope="col" className="px-4 py-3 font-semibold">
                      Starts
                    </th>
                    <th scope="col" className="px-4 py-3 font-semibold">
                      Ends
                    </th>
                    <th scope="col" className="px-4 py-3 font-semibold">
                      Submitted
                    </th>
                    <th scope="col" className="px-4 py-3 font-semibold">
                      Status
                    </th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border">
                  {requests.map((request) => (
                    <tr
                      key={request.id}
                      className="align-top transition-colors hover:bg-muted/40"
                    >
                      <td className="max-w-48 px-4 py-4 font-mono text-xs text-muted-foreground">
                        <span className="break-all">{request.id}</span>
                      </td>
                      <td className="max-w-48 px-4 py-4 font-mono text-xs text-muted-foreground">
                        <span className="break-all">{request.student_id}</span>
                      </td>
                      <td className="px-4 py-4 font-medium">
                        {request.student_name}
                      </td>
                      <td className="whitespace-nowrap px-4 py-4">
                        {request.roll_number}
                      </td>
                      <td className="whitespace-nowrap px-4 py-4">
                        {request.semester ?? "—"}
                      </td>
                      <td className="px-4 py-4">{request.department_name}</td>
                      <td className="whitespace-nowrap px-4 py-4">
                        {request.department_code || "—"}
                      </td>
                      <td className="whitespace-nowrap px-4 py-4">
                        {request.academic_year || "—"}
                      </td>
                      <td className="whitespace-nowrap px-4 py-4">
                        {request.section_name || "—"}
                      </td>
                      <td className="whitespace-nowrap px-4 py-4">
                        {request.permission_type_name}
                      </td>
                      <td className="max-w-64 whitespace-pre-wrap break-words px-4 py-4">
                        {request.reason}
                      </td>
                      <td className="max-w-56 whitespace-pre-wrap break-words px-4 py-4">
                        {request.destination || "—"}
                      </td>
                      <td className="whitespace-nowrap px-4 py-4">
                        {formatTimestamp(request.start_at)}
                      </td>
                      <td className="whitespace-nowrap px-4 py-4">
                        {formatTimestamp(request.end_at)}
                      </td>
                      <td className="whitespace-nowrap px-4 py-4">
                        {formatTimestamp(request.submitted_at)}
                      </td>
                      <td className="px-4 py-4">
                        <Badge variant="warning">Pending</Badge>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </CardContent>
        </Card>
      )}
    </div>
  );
}
