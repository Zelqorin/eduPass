import { useEffect, useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  AlertTriangle,
  Building2,
  CheckCircle2,
  LoaderCircle,
  Pencil,
  Plus,
  Power,
  RefreshCw,
  Search,
  Shield,
  UserCheck,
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
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { endpoints } from "@/lib/endpoints";
import type { Department, DepartmentInput } from "@/types/api";

type DepartmentDialog =
  | { kind: "create" }
  | { kind: "edit"; department: Department }
  | { kind: "assign-hod"; department: Department }
  | { kind: "toggle-status"; department: Department }
  | null;

type StatusFilter = "all" | "active" | "inactive";

type SaveDepartment =
  | { kind: "create"; payload: DepartmentInput }
  | { kind: "edit"; id: string; payload: DepartmentInput };

const CODE_PATTERN = /^[A-Za-z0-9._-]+$/;

function useEscapeToClose(enabled: boolean, onClose: () => void) {
  useEffect(() => {
    if (!enabled) return;
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") onClose();
    };
    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [enabled, onClose]);
}

export function DepartmentsPage() {
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState<StatusFilter>("all");
  const [dialog, setDialog] = useState<DepartmentDialog>(null);

  const departmentQuery = useQuery({
    queryKey: ["departments"],
    queryFn: endpoints.academic.departments,
  });

  const invalidateRelated = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ["departments"] }),
      queryClient.invalidateQueries({ queryKey: ["dashboard", "admin"] }),
      queryClient.invalidateQueries({ queryKey: ["faculty"] }),
    ]);
  };

  const saveDepartment = useMutation<Department, Error, SaveDepartment>({
    mutationFn: (input) =>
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
      await invalidateRelated();
    },
    onError: (error) => toast.error(error.message),
  });

  const toggleStatus = useMutation<
    Department,
    Error,
    { id: string; is_active: boolean }
  >({
    mutationFn: ({ id, is_active }) =>
      endpoints.academic.setDepartmentStatus(id, is_active),
    onSuccess: async (updated) => {
      toast.success(
        updated.is_active
          ? `${updated.name} activated.`
          : `${updated.name} deactivated.`
      );
      setDialog(null);
      await invalidateRelated();
    },
    onError: (error) => toast.error(error.message),
  });

  const assignHod = useMutation<
    Department,
    Error,
    { departmentId: string; hodId: string | null }
  >({
    mutationFn: ({ departmentId, hodId }) =>
      endpoints.academic.assignHod(departmentId, hodId),
    onSuccess: async (updated, vars) => {
      toast.success(
        vars.hodId
          ? `HOD assigned to ${updated.name}.`
          : `HOD removed from ${updated.name}.`
      );
      setDialog(null);
      await invalidateRelated();
    },
    onError: (error) => toast.error(error.message),
  });

  const departments = departmentQuery.data ?? [];
  const activeCount = departments.filter((d) => d.is_active !== false).length;
  const assignedHodCount = departments.filter((d) => Boolean(d.hod_name)).length;

  const visibleDepartments = useMemo(() => {
    const normalizedSearch = search.trim().toLocaleLowerCase();
    return departments.filter((department) => {
      const isActive = department.is_active !== false;
      if (statusFilter === "active" && !isActive) return false;
      if (statusFilter === "inactive" && isActive) return false;
      if (!normalizedSearch) return true;
      return `${department.name} ${department.code} ${department.hod_name ?? ""}`
        .toLocaleLowerCase()
        .includes(normalizedSearch);
    });
  }, [departments, search, statusFilter]);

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

  const hasFilters = search.trim().length > 0 || statusFilter !== "all";
  const showErrorMetric = departmentQuery.isError && !departmentQuery.data;

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Institution"
        title="Departments"
        description="Manage academic departments, HOD assignments, and activation status."
        actions={
          <>
            <Button
              type="button"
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
            <Button
              type="button"
              size="sm"
              onClick={() => setDialog({ kind: "create" })}
            >
              <Plus className="h-4 w-4" />
              <span>Add department</span>
            </Button>
          </>
        }
      />

      <div className="grid gap-4 sm:grid-cols-3">
        <Card>
          <CardContent className="flex items-center justify-between p-5">
            <div>
              <p className="text-sm font-medium text-muted-foreground">
                Total departments
              </p>
              <p className="mt-1 text-3xl font-bold tracking-tight">
                {departmentQuery.isLoading || showErrorMetric
                  ? "—"
                  : departments.length}
              </p>
            </div>
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-primary/10 text-primary">
              <Building2 className="h-5 w-5" aria-hidden="true" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="flex items-center justify-between p-5">
            <div>
              <p className="text-sm font-medium text-muted-foreground">
                Active departments
              </p>
              <p className="mt-1 text-3xl font-bold tracking-tight">
                {departmentQuery.isLoading || showErrorMetric ? "—" : activeCount}
              </p>
            </div>
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-emerald-50 text-emerald-700">
              <CheckCircle2 className="h-5 w-5" aria-hidden="true" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="flex items-center justify-between p-5">
            <div>
              <p className="text-sm font-medium text-muted-foreground">
                Assigned HODs
              </p>
              <p className="mt-1 text-3xl font-bold tracking-tight">
                {departmentQuery.isLoading || showErrorMetric
                  ? "—"
                  : assignedHodCount}
              </p>
            </div>
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-indigo-50 text-indigo-700">
              <Shield className="h-5 w-5" aria-hidden="true" />
            </div>
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader className="gap-4 lg:flex-row lg:items-center lg:justify-between">
          <div className="space-y-1.5">
            <CardTitle>Department directory</CardTitle>
            <CardDescription>
              Create, edit, assign HODs, and activate or deactivate departments.
            </CardDescription>
          </div>
          <div className="flex flex-col gap-2 sm:flex-row sm:items-center">
            <div
              role="group"
              aria-label="Filter by department status"
              className="inline-flex rounded-lg border bg-muted/40 p-1"
            >
              {(["all", "active", "inactive"] as const).map((value) => (
                <button
                  key={value}
                  type="button"
                  onClick={() => setStatusFilter(value)}
                  aria-pressed={statusFilter === value}
                  className={`rounded-md px-3 py-1 text-xs font-medium capitalize transition-colors ${
                    statusFilter === value
                      ? "bg-background text-foreground shadow-sm"
                      : "text-muted-foreground hover:text-foreground"
                  }`}
                >
                  {value}
                </button>
              ))}
            </div>
            <div className="relative w-full sm:w-64">
              <Search
                className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground"
                aria-hidden="true"
              />
              <Input
                aria-label="Search departments"
                placeholder="Search name, code, or HOD..."
                className="pl-9 pr-8"
                value={search}
                onChange={(event) => setSearch(event.target.value)}
              />
              {search && (
                <button
                  type="button"
                  aria-label="Clear search"
                  onClick={() => setSearch("")}
                  className="absolute right-2.5 top-1/2 -translate-y-1/2 text-muted-foreground hover:text-foreground"
                >
                  <X className="h-3.5 w-3.5" />
                </button>
              )}
            </div>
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
            <div
              className="space-y-3"
              role="status"
              aria-busy="true"
              aria-label="Loading departments"
            >
              {Array.from({ length: 4 }).map((_, index) => (
                <Skeleton key={index} className="h-14 w-full rounded-lg" />
              ))}
            </div>
          )}

          {departmentQuery.isError && departmentQuery.data && (
            <div className="mb-4">
              <ErrorState
                title="Refresh failed"
                message={
                  departmentQuery.error instanceof Error
                    ? departmentQuery.error.message
                    : "Showing the last loaded department data."
                }
                onRetry={() => void departmentQuery.refetch()}
              />
            </div>
          )}

          {!departmentQuery.isLoading &&
            !departmentQuery.isError &&
            departments.length === 0 && (
              <EmptyState
                title="No departments yet"
                description="Create the first department to start organizing students and faculty."
              />
            )}

          {!departmentQuery.isLoading &&
            (!departmentQuery.isError || departmentQuery.data) &&
            departments.length > 0 &&
            visibleDepartments.length === 0 && (
              <div className="space-y-3">
                <EmptyState
                  title="No matching departments"
                  description="Try a different search term or reset your filters."
                />
                {hasFilters && (
                  <div className="flex justify-center">
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      onClick={() => {
                        setSearch("");
                        setStatusFilter("all");
                      }}
                    >
                      Clear filters
                    </Button>
                  </div>
                )}
              </div>
            )}

          {!departmentQuery.isLoading &&
            (!departmentQuery.isError || departmentQuery.data) &&
            visibleDepartments.length > 0 && (
              <div className="overflow-x-auto">
                <table className="w-full min-w-[740px] text-left text-sm">
                  <thead>
                    <tr className="border-b border-border text-xs uppercase tracking-wide text-muted-foreground">
                      <th scope="col" className="px-3 py-3 font-semibold">
                        Department
                      </th>
                      <th scope="col" className="px-3 py-3 font-semibold">
                        Code
                      </th>
                      <th scope="col" className="px-3 py-3 font-semibold">
                        Assigned HOD
                      </th>
                      <th scope="col" className="px-3 py-3 font-semibold">
                        Status
                      </th>
                      <th
                        scope="col"
                        className="px-3 py-3 text-right font-semibold"
                      >
                        Actions
                      </th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-border">
                    {visibleDepartments.map((department) => {
                      const isActive = department.is_active !== false;
                      return (
                        <tr
                          key={department.id}
                          className="transition-colors hover:bg-muted/40"
                        >
                          <td className="px-3 py-4">
                            <div className="flex items-center gap-3">
                              <span
                                className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-lg ${
                                  isActive
                                    ? "bg-primary/10 text-primary"
                                    : "bg-muted text-muted-foreground"
                                }`}
                              >
                                <Building2 className="h-4 w-4" aria-hidden="true" />
                              </span>
                              <div className="min-w-0">
                                <p className="font-medium text-foreground">
                                  {department.name}
                                </p>
                                <p className="text-xs text-muted-foreground">
                                  {department.student_count ?? 0} students ·{" "}
                                  {department.faculty_count ?? 0} faculty
                                </p>
                              </div>
                            </div>
                          </td>
                          <td className="px-3 py-4">
                            <Badge variant="outline">{department.code}</Badge>
                          </td>
                          <td className="px-3 py-4">
                            {department.hod_name ? (
                              <div className="flex items-center gap-2">
                                <Shield
                                  className="h-4 w-4 shrink-0 text-indigo-600"
                                  aria-hidden="true"
                                />
                                <div className="min-w-0">
                                  <p className="truncate font-medium text-foreground">
                                    {department.hod_name}
                                  </p>
                                  {department.hod_college_id && (
                                    <p className="text-xs text-muted-foreground">
                                      {department.hod_college_id}
                                    </p>
                                  )}
                                </div>
                              </div>
                            ) : (
                              <Badge variant="outline" className="text-muted-foreground">
                                Unassigned
                              </Badge>
                            )}
                          </td>
                          <td className="px-3 py-4">
                            <Badge
                              className={
                                isActive
                                  ? "bg-emerald-50 text-emerald-700 hover:bg-emerald-50"
                                  : "bg-red-50 text-red-700 hover:bg-red-50"
                              }
                            >
                              {isActive ? "Active" : "Inactive"}
                            </Badge>
                          </td>
                          <td className="px-3 py-4">
                            <div className="flex justify-end gap-1">
                              <Button
                                type="button"
                                variant="ghost"
                                size="sm"
                                aria-label={`Assign HOD for ${department.name}`}
                                title="Assign or change HOD"
                                onClick={() =>
                                  setDialog({ kind: "assign-hod", department })
                                }
                              >
                                <UserCheck className="h-4 w-4" />
                                <span className="hidden sm:inline">
                                  Assign HOD
                                </span>
                              </Button>
                              <Button
                                type="button"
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
                                type="button"
                                variant="ghost"
                                size="icon"
                                className={
                                  isActive
                                    ? "text-amber-600 hover:bg-amber-50 hover:text-amber-700"
                                    : "text-emerald-600 hover:bg-emerald-50 hover:text-emerald-700"
                                }
                                aria-label={
                                  isActive
                                    ? `Deactivate ${department.name}`
                                    : `Activate ${department.name}`
                                }
                                title={
                                  isActive
                                    ? "Deactivate department"
                                    : "Activate department"
                                }
                                onClick={() =>
                                  setDialog({
                                    kind: "toggle-status",
                                    department,
                                  })
                                }
                              >
                                <Power className="h-4 w-4" />
                              </Button>
                            </div>
                          </td>
                        </tr>
                      );
                    })}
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
      {dialog?.kind === "assign-hod" && (
        <AssignHodDialog
          key={`hod-${dialog.department.id}`}
          department={dialog.department}
          isSaving={assignHod.isPending}
          onClose={() => setDialog(null)}
          onConfirm={(hodId) =>
            assignHod.mutate({
              departmentId: dialog.department.id,
              hodId,
            })
          }
        />
      )}
      {dialog?.kind === "toggle-status" && (
        <ToggleDepartmentStatusDialog
          department={dialog.department}
          isSaving={toggleStatus.isPending}
          onClose={() => setDialog(null)}
          onConfirm={() =>
            toggleStatus.mutate({
              id: dialog.department.id,
              is_active: dialog.department.is_active === false,
            })
          }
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
  const [errors, setErrors] = useState<{ name?: string; code?: string }>({});

  useEscapeToClose(!isSaving, onClose);

  const title = mode === "create" ? "Add department" : "Edit department";

  const handleSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    const normalizedName = name.trim();
    const normalizedCode = code.trim().toUpperCase();
    const nextErrors: { name?: string; code?: string } = {};

    if (normalizedName.length < 2 || normalizedName.length > 100) {
      nextErrors.name = "Department name must be between 2 and 100 characters.";
    }
    if (normalizedCode.length < 2 || normalizedCode.length > 20) {
      nextErrors.code = "Department code must be between 2 and 20 characters.";
    } else if (!CODE_PATTERN.test(normalizedCode)) {
      nextErrors.code =
        "Use only letters, numbers, dots, underscores, or hyphens.";
    }

    setErrors(nextErrors);
    if (Object.keys(nextErrors).length > 0) return;

    onSubmit({ name: normalizedName, code: normalizedCode });
  };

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
              Department details are saved directly to the database.
            </p>
          </div>
          <Button
            type="button"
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
          noValidate
          className="space-y-5 px-6 py-5"
          onSubmit={handleSubmit}
        >
          <div className="space-y-2">
            <Label htmlFor="department-name">Department name</Label>
            <Input
              id="department-name"
              autoFocus
              maxLength={100}
              placeholder="e.g. Computer Science and Engineering"
              value={name}
              aria-invalid={Boolean(errors.name)}
              aria-describedby={errors.name ? "department-name-error" : undefined}
              onChange={(event) => {
                setName(event.target.value);
                if (errors.name) setErrors((prev) => ({ ...prev, name: undefined }));
              }}
              disabled={isSaving}
            />
            {errors.name ? (
              <p
                id="department-name-error"
                role="alert"
                className="text-xs font-medium text-red-600"
              >
                {errors.name}
              </p>
            ) : (
              <p className="text-xs text-muted-foreground">
                Use the official name shown in academic records.
              </p>
            )}
          </div>
          <div className="space-y-2">
            <Label htmlFor="department-code">Department code</Label>
            <Input
              id="department-code"
              maxLength={20}
              placeholder="e.g. CSE"
              value={code}
              aria-invalid={Boolean(errors.code)}
              aria-describedby={errors.code ? "department-code-error" : undefined}
              onChange={(event) => {
                setCode(event.target.value.toUpperCase());
                if (errors.code) setErrors((prev) => ({ ...prev, code: undefined }));
              }}
              disabled={isSaving}
            />
            {errors.code ? (
              <p
                id="department-code-error"
                role="alert"
                className="text-xs font-medium text-red-600"
              >
                {errors.code}
              </p>
            ) : (
              <p className="text-xs text-muted-foreground">
                Unique uppercase code (letters, numbers, dot, underscore, hyphen).
              </p>
            )}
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
              ) : mode === "create" ? (
                <Plus className="h-4 w-4" />
              ) : (
                <Pencil className="h-4 w-4" />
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

function AssignHodDialog({
  department,
  isSaving,
  onClose,
  onConfirm,
}: {
  department: Department;
  isSaving: boolean;
  onClose: () => void;
  onConfirm: (hodId: string | null) => void;
}) {
  const [selectedHodId, setSelectedHodId] = useState(department.hod_id ?? "");
  useEscapeToClose(!isSaving, onClose);

  const candidatesQuery = useQuery({
    queryKey: ["departments", department.id, "hod-candidates"],
    queryFn: () => endpoints.academic.hodCandidates(department.id),
  });

  const candidates = candidatesQuery.data ?? [];
  const currentHodId = department.hod_id ?? "";
  const isUnchanged = selectedHodId === currentHodId;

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
        aria-labelledby="assign-hod-title"
        className="w-full max-w-lg rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="flex items-start justify-between border-b border-border px-6 py-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">
              {department.code}
            </p>
            <h3 id="assign-hod-title" className="mt-1 text-lg font-semibold">
              Assign HOD — {department.name}
            </h3>
            <p className="mt-1 text-sm text-muted-foreground">
              Select an active faculty member from this department to serve as
              Head of Department. Any previous HOD in this department will be
              changed back to Faculty.
            </p>
          </div>
          <Button
            type="button"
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
            onConfirm(selectedHodId ? selectedHodId : null);
          }}
        >
          {candidatesQuery.isLoading && (
            <Skeleton className="h-10 w-full rounded-md" />
          )}

          {candidatesQuery.isError && (
            <ErrorState
              title="Could not load eligible faculty"
              message={
                candidatesQuery.error instanceof Error
                  ? candidatesQuery.error.message
                  : "Failed to load faculty members for this department."
              }
              onRetry={() => void candidatesQuery.refetch()}
            />
          )}

          {!candidatesQuery.isLoading && !candidatesQuery.isError && (
            <div className="space-y-2">
              <Label htmlFor="department-hod-select">Head of Department</Label>
              <select
                id="department-hod-select"
                value={selectedHodId}
                onChange={(event) => setSelectedHodId(event.target.value)}
                disabled={isSaving}
                className="flex h-10 w-full rounded-md border border-input bg-card px-3 py-2 text-sm ring-offset-background focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-50"
              >
                <option value="">No HOD assigned</option>
                {candidates.map((candidate) => (
                  <option key={candidate.id} value={candidate.id}>
                    {candidate.full_name} ({candidate.college_id})
                    {candidate.role === "hod" ? " — Current HOD" : ""}
                    {candidate.designation ? ` · ${candidate.designation}` : ""}
                  </option>
                ))}
              </select>
              {candidates.length === 0 && (
                <p className="text-xs text-amber-700">
                  No active faculty members belong to this department yet. Add
                  or transfer a faculty member first.
                </p>
              )}
            </div>
          )}

          <div className="flex flex-col-reverse gap-2 border-t border-border pt-4 sm:flex-row sm:justify-end">
            <Button
              type="button"
              variant="outline"
              onClick={onClose}
              disabled={isSaving}
            >
              Cancel
            </Button>
            <Button
              type="submit"
              disabled={
                isSaving ||
                candidatesQuery.isLoading ||
                candidatesQuery.isError ||
                isUnchanged
              }
            >
              {isSaving ? (
                <LoaderCircle className="h-4 w-4 animate-spin" />
              ) : (
                <UserCheck className="h-4 w-4" />
              )}
              <span>{isSaving ? "Saving..." : "Save HOD assignment"}</span>
            </Button>
          </div>
        </form>
      </section>
    </div>
  );
}

function ToggleDepartmentStatusDialog({
  department,
  isSaving,
  onClose,
  onConfirm,
}: {
  department: Department;
  isSaving: boolean;
  onClose: () => void;
  onConfirm: () => void;
}) {
  const isCurrentlyActive = department.is_active !== false;
  useEscapeToClose(!isSaving, onClose);

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4 backdrop-blur-sm"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !isSaving) onClose();
      }}
    >
      <section
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="toggle-department-title"
        aria-describedby="toggle-department-description"
        className="w-full max-w-md rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="p-6">
          <div
            className={`mb-4 flex h-11 w-11 items-center justify-center rounded-full ${
              isCurrentlyActive
                ? "bg-amber-50 text-amber-600"
                : "bg-emerald-50 text-emerald-600"
            }`}
          >
            {isCurrentlyActive ? (
              <AlertTriangle className="h-5 w-5" aria-hidden="true" />
            ) : (
              <CheckCircle2 className="h-5 w-5" aria-hidden="true" />
            )}
          </div>
          <h3 id="toggle-department-title" className="text-lg font-semibold">
            {isCurrentlyActive ? "Deactivate" : "Activate"} {department.name}?
          </h3>
          <p
            id="toggle-department-description"
            className="mt-2 text-sm leading-6 text-muted-foreground"
          >
            {isCurrentlyActive
              ? "Deactivating marks this department inactive without deleting any student, faculty, section, or permission history. You can reactivate it at any time."
              : "Reactivating restores this department to active status across the admin panel."}
          </p>
        </div>
        <div className="flex flex-col-reverse gap-2 border-t border-border bg-muted/30 px-6 py-4 sm:flex-row sm:justify-end">
          <Button
            type="button"
            variant="outline"
            onClick={onClose}
            disabled={isSaving}
          >
            Cancel
          </Button>
          <Button
            type="button"
            variant={isCurrentlyActive ? "destructive" : "default"}
            onClick={onConfirm}
            disabled={isSaving}
          >
            {isSaving ? (
              <LoaderCircle className="h-4 w-4 animate-spin" />
            ) : (
              <Power className="h-4 w-4" />
            )}
            <span>
              {isSaving
                ? "Updating..."
                : isCurrentlyActive
                  ? "Deactivate department"
                  : "Activate department"}
            </span>
          </Button>
        </div>
      </section>
    </div>
  );
}
