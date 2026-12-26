import { useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  AlertTriangle,
  Building2,
  CalendarDays,
  LoaderCircle,
  Pencil,
  Plus,
  RefreshCw,
  Search,
  Trash2,
  X,
} from "lucide-react";
import { toast } from "sonner";
import {
  EmptyState,
  ErrorState,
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
import { Input } from "@/components/ui/input";
import { endpoints } from "@/lib/endpoints";
import type { Department, DepartmentInput } from "@/types/api";

type DepartmentDialog =
  | { kind: "create" }
  | { kind: "edit"; department: Department }
  | { kind: "delete"; department: Department }
  | null;

type SaveDepartment =
  | { kind: "create"; payload: DepartmentInput }
  | { kind: "edit"; id: string; payload: DepartmentInput };

function formatCreatedAt(value: string): string {
  const date = new Date(value);
  return Number.isNaN(date.getTime())
    ? "Date unavailable"
    : new Intl.DateTimeFormat(undefined, {
        year: "numeric",
        month: "short",
        day: "numeric",
      }).format(date);
}

export function DepartmentsPage() {
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [dialog, setDialog] = useState<DepartmentDialog>(null);
  const departmentQuery = useQuery({
    queryKey: ["departments"],
    queryFn: endpoints.academic.departments,
  });

  const saveDepartment = useMutation<
    Department | Department[],
    Error,
    SaveDepartment
  >({
    mutationFn: (input: SaveDepartment) =>
      input.kind === "create"
        ? endpoints.academic.createDepartment(input.payload)
        : endpoints.academic.updateDepartment(input.id, input.payload),
    onSuccess: async (_, input) => {
      toast.success(
        input.kind === "create"
          ? "Department created successfully."
          : "Department updated successfully."
      );
      setDialog(null);
      await queryClient.invalidateQueries({ queryKey: ["departments"] });
    },
    onError: (error) => toast.error(error.message),
  });

  const deleteDepartment = useMutation({
    mutationFn: endpoints.academic.deleteDepartment,
    onSuccess: async () => {
      toast.success("Department deleted successfully.");
      setDialog(null);
      await queryClient.invalidateQueries({ queryKey: ["departments"] });
    },
    onError: (error) => toast.error(error.message),
  });

  const departments = departmentQuery.data ?? [];
  const visibleDepartments = useMemo(() => {
    const normalizedSearch = search.trim().toLocaleLowerCase();
    if (!normalizedSearch) return departments;
    return departments.filter((department) =>
      `${department.name} ${department.code}`
        .toLocaleLowerCase()
        .includes(normalizedSearch)
    );
  }, [departments, search]);

  const submitDepartment = (payload: DepartmentInput) => {
    if (dialog?.kind === "create") {
      saveDepartment.mutate({ kind: "create", payload });
    } else if (dialog?.kind === "edit") {
      saveDepartment.mutate({
        kind: "edit",
        id: dialog.department.id,
        payload,
      });
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Institution"
        title="Departments"
        description="Create and maintain the academic departments used across EduPass."
        actions={
          <>
            <Button
              variant="outline"
              size="sm"
              onClick={() => void departmentQuery.refetch()}
              disabled={departmentQuery.isFetching}
            >
              <RefreshCw
                className={`h-3.5 w-3.5 ${
                  departmentQuery.isFetching ? "animate-spin" : ""
                }`}
              />
              <span>Refresh</span>
            </Button>
            <Button size="sm" onClick={() => setDialog({ kind: "create" })}>
              <Plus className="h-4 w-4" />
              <span>Add department</span>
            </Button>
          </>
        }
      />

      <div className="grid gap-4 sm:grid-cols-2">
        <Card>
          <CardContent className="flex items-center justify-between p-5">
            <div>
              <p className="text-sm font-medium text-muted-foreground">
                Total departments
              </p>
              <p className="mt-1 text-3xl font-bold tracking-tight">
                {departmentQuery.isLoading ? "—" : departments.length}
              </p>
            </div>
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-primary/10 text-primary">
              <Building2 className="h-5 w-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="flex items-center justify-between p-5">
            <div>
              <p className="text-sm font-medium text-muted-foreground">
                Matching departments
              </p>
              <p className="mt-1 text-3xl font-bold tracking-tight">
                {departmentQuery.isLoading ? "—" : visibleDepartments.length}
              </p>
            </div>
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-sky-50 text-sky-700">
              <Search className="h-5 w-5" />
            </div>
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader className="gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div className="space-y-1.5">
            <CardTitle>Department directory</CardTitle>
            <CardDescription>
              View, search, and manage departments in the institution.
            </CardDescription>
          </div>
          <div className="relative w-full sm:max-w-xs">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
            <Input
              aria-label="Search departments"
              placeholder="Search name or code..."
              className="pl-9"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
            />
          </div>
        </CardHeader>
        <CardContent>
          {departmentQuery.isError && !departmentQuery.data && (
            <ErrorState
              title="Departments could not be loaded"
              message={
                departmentQuery.error instanceof Error
                  ? departmentQuery.error.message
                  : "The departments endpoint could not be reached."
              }
              onRetry={() => void departmentQuery.refetch()}
            />
          )}

          {departmentQuery.isLoading && (
            <div className="space-y-3" aria-label="Loading departments">
              {Array.from({ length: 4 }).map((_, index) => (
                <div
                  key={index}
                  className="h-14 animate-pulse rounded-lg bg-muted"
                />
              ))}
            </div>
          )}

          {departmentQuery.isError && departmentQuery.data && (
            <div className="mb-4">
              <ErrorState
                title="Refresh failed"
                message="Showing the last loaded department data."
                onRetry={() => void departmentQuery.refetch()}
              />
            </div>
          )}

          {!departmentQuery.isLoading &&
            !departmentQuery.isError &&
            departments.length === 0 && (
              <EmptyState
                title="No departments yet"
                description="Create the first department to start organizing students and staff."
              />
            )}

          {!departmentQuery.isLoading &&
            (!departmentQuery.isError || departmentQuery.data) &&
            departments.length > 0 &&
            visibleDepartments.length === 0 && (
              <EmptyState
                title="No matching departments"
                description="Try another department name or code, or clear the search."
              />
            )}

          {!departmentQuery.isLoading &&
            (!departmentQuery.isError || departmentQuery.data) &&
            visibleDepartments.length > 0 && (
              <div className="overflow-x-auto">
                <table className="w-full min-w-[600px] text-left text-sm">
                  <thead>
                    <tr className="border-b border-border text-xs uppercase tracking-wide text-muted-foreground">
                      <th scope="col" className="px-3 py-3 font-semibold">
                        Department
                      </th>
                      <th scope="col" className="px-3 py-3 font-semibold">
                        Code
                      </th>
                      <th scope="col" className="px-3 py-3 font-semibold">
                        Created
                      </th>
                      <th scope="col" className="px-3 py-3 text-right font-semibold">
                        Actions
                      </th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-border">
                    {visibleDepartments.map((department) => (
                      <tr
                        key={department.id}
                        className="transition-colors hover:bg-muted/40"
                      >
                        <td className="px-3 py-4">
                          <div className="flex items-center gap-3">
                            <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-primary/10 text-primary">
                              <Building2 className="h-4 w-4" />
                            </span>
                            <span className="font-medium text-foreground">
                              {department.name}
                            </span>
                          </div>
                        </td>
                        <td className="px-3 py-4">
                          <Badge variant="outline">{department.code}</Badge>
                        </td>
                        <td className="px-3 py-4 text-muted-foreground">
                          <span className="inline-flex items-center gap-2">
                            <CalendarDays className="h-4 w-4" />
                            {formatCreatedAt(department.created_at)}
                          </span>
                        </td>
                        <td className="px-3 py-4">
                          <div className="flex justify-end gap-1">
                            <Button
                              variant="ghost"
                              size="icon"
                              aria-label={`Edit ${department.name}`}
                              title={`Edit ${department.name}`}
                              onClick={() =>
                                setDialog({ kind: "edit", department })
                              }
                            >
                              <Pencil className="h-4 w-4" />
                            </Button>
                            <Button
                              variant="ghost"
                              size="icon"
                              className="text-red-600 hover:bg-red-50 hover:text-red-700"
                              aria-label={`Delete ${department.name}`}
                              title={`Delete ${department.name}`}
                              onClick={() =>
                                setDialog({ kind: "delete", department })
                              }
                            >
                              <Trash2 className="h-4 w-4" />
                            </Button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
                <p className="pt-3 text-xs text-muted-foreground">
                  Showing {visibleDepartments.length} of {departments.length}{" "}
                  departments
                </p>
              </div>
            )}
        </CardContent>
      </Card>

      {dialog?.kind === "create" && (
        <DepartmentFormDialog
          key="create"
          mode="create"
          isSaving={saveDepartment.isPending}
          onClose={() => setDialog(null)}
          onSubmit={submitDepartment}
        />
      )}
      {dialog?.kind === "edit" && (
        <DepartmentFormDialog
          key={dialog.department.id}
          mode="edit"
          department={dialog.department}
          isSaving={saveDepartment.isPending}
          onClose={() => setDialog(null)}
          onSubmit={submitDepartment}
        />
      )}
      {dialog?.kind === "delete" && (
        <DeleteDepartmentDialog
          department={dialog.department}
          isDeleting={deleteDepartment.isPending}
          onClose={() => setDialog(null)}
          onConfirm={() => deleteDepartment.mutate(dialog.department.id)}
        />
      )}
    </div>
  );
}

function DepartmentFormDialog({
  mode,
  department,
  isSaving,
  onClose,
  onSubmit,
}: {
  mode: "create" | "edit";
  department?: Department;
  isSaving: boolean;
  onClose: () => void;
  onSubmit: (payload: DepartmentInput) => void;
}) {
  const [name, setName] = useState(department?.name ?? "");
  const [code, setCode] = useState(department?.code ?? "");
  const title = mode === "create" ? "Add department" : "Edit department";

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center overflow-y-auto bg-slate-950/50 p-4 backdrop-blur-sm"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !isSaving) onClose();
      }}
    >
      <section
        role="dialog"
        aria-modal="true"
        aria-labelledby="department-dialog-title"
        className="w-full max-w-lg rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="flex items-start justify-between border-b border-border px-6 py-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">
              Institution
            </p>
            <h3
              id="department-dialog-title"
              className="mt-1 text-lg font-semibold"
            >
              {title}
            </h3>
            <p className="mt-1 text-sm text-muted-foreground">
              Department details are saved to the EduPass backend.
            </p>
          </div>
          <Button
            variant="ghost"
            size="icon"
            aria-label="Close dialog"
            onClick={onClose}
            disabled={isSaving}
          >
            <X className="h-4 w-4" />
          </Button>
        </div>
        <form
          className="space-y-5 px-6 py-5"
          onSubmit={(event) => {
            event.preventDefault();
            const normalizedName = name.trim();
            const normalizedCode = code.trim().toUpperCase();
            if (normalizedName.length < 2 || normalizedCode.length < 2) {
              toast.error(
                "Department name and code must each contain at least 2 characters."
              );
              return;
            }
            onSubmit({ name: normalizedName, code: normalizedCode });
          }}
        >
          <div className="space-y-2">
            <label
              htmlFor="department-name"
              className="text-sm font-medium text-foreground"
            >
              Department name
            </label>
            <Input
              id="department-name"
              autoFocus
              required
              minLength={2}
              maxLength={100}
              placeholder="e.g. Computer Science and Engineering"
              value={name}
              onChange={(event) => setName(event.target.value)}
              disabled={isSaving}
            />
            <p className="text-xs text-muted-foreground">
              Use the official name shown in academic records.
            </p>
          </div>
          <div className="space-y-2">
            <label
              htmlFor="department-code"
              className="text-sm font-medium text-foreground"
            >
              Department code
            </label>
            <Input
              id="department-code"
              required
              minLength={2}
              maxLength={20}
              placeholder="e.g. CSE"
              value={code}
              onChange={(event) => setCode(event.target.value.toUpperCase())}
              disabled={isSaving}
            />
            <p className="text-xs text-muted-foreground">
              Codes are stored in uppercase and must be unique.
            </p>
          </div>
          <div className="flex flex-col-reverse gap-2 border-t border-border pt-4 sm:flex-row sm:justify-end">
            <Button
              type="button"
              variant="outline"
              onClick={onClose}
              disabled={isSaving}
            >
              Cancel
            </Button>
            <Button type="submit" disabled={isSaving}>
              {isSaving ? (
                <LoaderCircle className="h-4 w-4 animate-spin" />
              ) : (
                <Plus className="h-4 w-4" />
              )}
              <span>
                {isSaving
                  ? "Saving..."
                  : mode === "create"
                    ? "Create department"
                    : "Save changes"}
              </span>
            </Button>
          </div>
        </form>
      </section>
    </div>
  );
}

function DeleteDepartmentDialog({
  department,
  isDeleting,
  onClose,
  onConfirm,
}: {
  department: Department;
  isDeleting: boolean;
  onClose: () => void;
  onConfirm: () => void;
}) {
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4 backdrop-blur-sm">
      <section
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="delete-department-title"
        aria-describedby="delete-department-description"
        className="w-full max-w-md rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="p-6">
          <div className="mb-4 flex h-11 w-11 items-center justify-center rounded-full bg-red-50 text-red-600">
            <AlertTriangle className="h-5 w-5" />
          </div>
          <h3 id="delete-department-title" className="text-lg font-semibold">
            Delete {department.name}?
          </h3>
          <p
            id="delete-department-description"
            className="mt-2 text-sm leading-6 text-muted-foreground"
          >
            This removes the department only if no existing records depend on
            it. Departments referenced by sections or staff cannot be deleted.
            No related data will be removed.
          </p>
        </div>
        <div className="flex flex-col-reverse gap-2 border-t border-border bg-muted/30 px-6 py-4 sm:flex-row sm:justify-end">
          <Button
            variant="outline"
            onClick={onClose}
            disabled={isDeleting}
          >
            Cancel
          </Button>
          <Button
            variant="destructive"
            onClick={onConfirm}
            disabled={isDeleting}
          >
            {isDeleting ? (
              <LoaderCircle className="h-4 w-4 animate-spin" />
            ) : (
              <Trash2 className="h-4 w-4" />
            )}
            <span>{isDeleting ? "Deleting..." : "Delete department"}</span>
          </Button>
        </div>
      </section>
    </div>
  );
}
