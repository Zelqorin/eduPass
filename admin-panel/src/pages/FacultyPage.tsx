import { useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  AlertTriangle,
  LoaderCircle,
  Pencil,
  RefreshCw,
  Search,
  Trash2,
  UserRound,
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
import type { AdminFaculty, Department, UpdateFacultyInput } from "@/types/api";

type FacultyDialog =
  | { kind: "edit"; faculty: AdminFaculty }
  | { kind: "deactivate"; faculty: AdminFaculty }
  | null;

type FacultyRole = "faculty" | "hod";

function SelectClassName() {
  return "h-10 w-full rounded-lg border border-input bg-card px-3 text-sm text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring disabled:cursor-not-allowed disabled:opacity-50";
}

export function FacultyPage() {
  const queryClient = useQueryClient();
  const [departmentId, setDepartmentId] = useState("");
  const [role, setRole] = useState<FacultyRole>("faculty");
  const [loadedDepartmentId, setLoadedDepartmentId] = useState<string | null>(
    null
  );
  const [loadedRole, setLoadedRole] = useState<FacultyRole | null>(null);
  const [requestVersion, setRequestVersion] = useState(0);
  const [search, setSearch] = useState("");
  const [showInactive, setShowInactive] = useState(false);
  const [dialog, setDialog] = useState<FacultyDialog>(null);

  const departmentQuery = useQuery({
    queryKey: ["departments"],
    queryFn: endpoints.academic.departments,
  });
  const facultyQuery = useQuery({
    queryKey: ["admin-faculty", loadedDepartmentId, loadedRole, requestVersion],
    queryFn: () => {
      if (!loadedDepartmentId || !loadedRole) {
        throw new Error("Choose a department and role before loading records.");
      }
      return endpoints.faculty.list(loadedDepartmentId, loadedRole);
    },
    enabled: loadedDepartmentId !== null && loadedRole !== null,
  });

  const updateFaculty = useMutation({
    mutationFn: ({
      facultyId,
      payload,
    }: {
      facultyId: string;
      payload: UpdateFacultyInput;
    }) => endpoints.faculty.update(facultyId, payload),
    onSuccess: async () => {
      toast.success("Staff details updated successfully.");
      setDialog(null);
      await queryClient.invalidateQueries({ queryKey: ["admin-faculty"] });
    },
    onError: (error) => toast.error(error.message),
  });

  const deactivateFaculty = useMutation({
    mutationFn: endpoints.faculty.delete,
    onSuccess: async (result) => {
      toast.success(result.message);
      setDialog(null);
      await queryClient.invalidateQueries({ queryKey: ["admin-faculty"] });
    },
    onError: (error) => toast.error(error.message),
  });

  const departments = departmentQuery.data ?? [];
  const faculty = facultyQuery.data ?? [];
  const loadedDepartmentName = departments.find(
    (department) => department.id === loadedDepartmentId
  )?.name;
  const visibleFaculty = useMemo(() => {
    const normalizedSearch = search.trim().toLocaleLowerCase();
    return faculty.filter((record) => {
      if (!showInactive && !record.is_active) return false;
      if (!normalizedSearch) return true;
      return [
        record.full_name,
        record.college_id,
        record.employee_id,
        record.designation,
        record.role,
      ]
        .join(" ")
        .toLocaleLowerCase()
        .includes(normalizedSearch);
    });
  }, [faculty, search, showInactive]);

  const retrieveFaculty = () => {
    if (!departmentId) {
      toast.error("Select a department to retrieve staff records.");
      return;
    }
    setLoadedDepartmentId(departmentId);
    setLoadedRole(role);
    setRequestVersion((version) => version + 1);
  };

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Institution"
        title="Faculty & HODs"
        description="View and manage faculty and HOD accounts by department."
        actions={
          <Button
            variant="outline"
            size="sm"
            onClick={() => {
              void departmentQuery.refetch();
              if (loadedDepartmentId && loadedRole) {
                setRequestVersion((version) => version + 1);
              }
            }}
            disabled={departmentQuery.isFetching || facultyQuery.isFetching}
          >
            <RefreshCw
              className={`h-3.5 w-3.5 ${
                departmentQuery.isFetching || facultyQuery.isFetching
                  ? "animate-spin"
                  : ""
              }`}
            />
            <span>Refresh</span>
          </Button>
        }
      />

      <Card>
        <CardHeader>
          <CardTitle>Choose a department</CardTitle>
          <CardDescription>
            Select a department and staff role to load matching records.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          {departmentQuery.isError && (
            <ErrorState
              title="Departments could not be loaded"
              message="Check the departments endpoint and try again."
              onRetry={() => void departmentQuery.refetch()}
            />
          )}
          <div className="grid gap-4 md:grid-cols-[1fr_220px_auto] md:items-end">
            <div className="space-y-2">
              <label
                htmlFor="faculty-department"
                className="text-sm font-medium"
              >
                Department
              </label>
              <select
                id="faculty-department"
                className={SelectClassName()}
                value={departmentId}
                onChange={(event) => setDepartmentId(event.target.value)}
                disabled={departmentQuery.isLoading || departmentQuery.isError}
              >
                <option value="">Select a department</option>
                {departments.map((department: Department) => (
                  <option key={department.id} value={department.id}>
                    {department.name} ({department.code})
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-2">
              <label htmlFor="faculty-role" className="text-sm font-medium">
                Staff role
              </label>
              <select
                id="faculty-role"
                className={SelectClassName()}
                value={role}
                onChange={(event) =>
                  setRole(event.target.value as FacultyRole)
                }
              >
                <option value="faculty">Faculty</option>
                <option value="hod">HOD</option>
              </select>
            </div>
            <Button
              onClick={retrieveFaculty}
              disabled={!departmentId || facultyQuery.isFetching}
              className="w-full md:w-auto"
            >
              {facultyQuery.isFetching ? (
                <LoaderCircle className="h-4 w-4 animate-spin" />
              ) : (
                <Search className="h-4 w-4" />
              )}
              <span>Retrieve records</span>
            </Button>
          </div>
        </CardContent>
      </Card>

      {(loadedDepartmentId === null || loadedRole === null) && (
        <EmptyState
          title="Select a department and role to get started"
          description="Choose a department and either Faculty or HOD, then retrieve matching records."
        />
      )}

      {loadedDepartmentId !== null &&
        loadedRole !== null &&
        facultyQuery.isLoading && (
        <Card>
          <CardContent className="space-y-3 p-5">
            <div className="h-4 w-48 animate-pulse rounded bg-muted" />
            <div className="h-12 animate-pulse rounded-lg bg-muted" />
            <div className="h-12 animate-pulse rounded-lg bg-muted" />
            <div className="h-12 animate-pulse rounded-lg bg-muted" />
          </CardContent>
        </Card>
      )}

      {facultyQuery.isError && (
        <ErrorState
          title="Staff records could not be loaded"
          message={
            facultyQuery.error instanceof Error
              ? facultyQuery.error.message
              : "The faculty endpoint could not be reached."
          }
          onRetry={() => setRequestVersion((version) => version + 1)}
        />
      )}

      {loadedDepartmentId !== null &&
        loadedRole !== null &&
        facultyQuery.data &&
        !facultyQuery.isError && (
          <Card>
            <CardHeader className="gap-4 lg:flex-row lg:items-center lg:justify-between">
              <div className="space-y-1.5">
                <CardTitle>Staff directory</CardTitle>
                <CardDescription>
                  {loadedDepartmentName ?? "Selected department"}
                  {" · "}
                  {loadedRole === "hod" ? "HOD" : "Faculty"}
                  {" · "}
                  {faculty.length} record{faculty.length === 1 ? "" : "s"}{" "}
                  loaded
                </CardDescription>
              </div>
              <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
                <label className="flex items-center gap-2 whitespace-nowrap text-xs text-muted-foreground">
                  <input
                    type="checkbox"
                    className="h-4 w-4 rounded border-input accent-primary"
                    checked={showInactive}
                    onChange={(event) => setShowInactive(event.target.checked)}
                  />
                  Include inactive staff
                </label>
                <div className="relative w-full sm:w-64">
                  <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
                  <Input
                    aria-label="Search staff records"
                    placeholder="Search name, employee ID..."
                    className="pl-9"
                    value={search}
                    onChange={(event) => setSearch(event.target.value)}
                  />
                </div>
              </div>
            </CardHeader>
            <CardContent>
              {visibleFaculty.length === 0 ? (
                <EmptyState
                  title={
                    faculty.length === 0
                      ? `No ${loadedRole === "hod" ? "HOD" : "faculty"} found`
                      : "No matching faculty"
                  }
                  description={
                    faculty.length === 0
                      ? `No ${loadedRole === "hod" ? "HOD" : "faculty"} records match this department.`
                      : showInactive
                        ? "Try another name, college ID, employee ID, or role."
                        : "Try another search or include inactive staff accounts."
                  }
                />
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full min-w-[850px] text-left text-sm">
                    <thead>
                      <tr className="border-b border-border text-xs uppercase tracking-wide text-muted-foreground">
                        <th scope="col" className="px-3 py-3 font-semibold">
                          Faculty member
                        </th>
                        <th scope="col" className="px-3 py-3 font-semibold">
                          Employee ID
                        </th>
                        <th scope="col" className="px-3 py-3 font-semibold">
                          Designation
                        </th>
                        <th scope="col" className="px-3 py-3 font-semibold">
                          Role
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
                      {visibleFaculty.map((record) => (
                        <tr
                          key={record.faculty_id}
                          className="transition-colors hover:bg-muted/40"
                        >
                          <td className="px-3 py-4">
                            <div className="flex items-center gap-3">
                              <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-primary/10 text-primary">
                                <UserRound className="h-4 w-4" />
                              </span>
                              <div className="min-w-0">
                                <p className="truncate font-medium text-foreground">
                                  {record.full_name}
                                </p>
                                <p className="truncate text-xs text-muted-foreground">
                                  {record.college_id}
                                </p>
                              </div>
                            </div>
                          </td>
                          <td className="px-3 py-4 font-mono text-xs">
                            {record.employee_id || "—"}
                          </td>
                          <td className="px-3 py-4 text-muted-foreground">
                            {record.designation || "—"}
                          </td>
                          <td className="px-3 py-4">
                            <Badge variant="outline">
                              {record.role === "hod" ? "HOD" : "Faculty"}
                            </Badge>
                          </td>
                          <td className="px-3 py-4">
                            <Badge
                              variant={record.is_active ? "success" : "warning"}
                            >
                              {record.is_active ? "Active" : "Inactive"}
                            </Badge>
                          </td>
                          <td className="px-3 py-4">
                            <div className="flex justify-end gap-1">
                              <Button
                                variant="ghost"
                                size="icon"
                                aria-label={`Edit ${record.full_name}`}
                                title={`Edit ${record.full_name}`}
                                onClick={() =>
                                  setDialog({ kind: "edit", faculty: record })
                                }
                              >
                                <Pencil className="h-4 w-4" />
                              </Button>
                              {record.is_active && (
                                <Button
                                  variant="ghost"
                                  size="icon"
                                  className="text-red-600 hover:bg-red-50 hover:text-red-700"
                                  aria-label={`Delete ${record.full_name}`}
                                  title={`Delete ${record.full_name}`}
                                  onClick={() =>
                                    setDialog({
                                      kind: "deactivate",
                                      faculty: record,
                                    })
                                  }
                                >
                                  <Trash2 className="h-4 w-4" />
                                </Button>
                              )}
                            </div>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                  <p className="pt-3 text-xs text-muted-foreground">
                    Showing {visibleFaculty.length} of {faculty.length}{" "}
                    {loadedRole === "hod" ? "HOD" : "faculty"} records
                  </p>
                </div>
              )}
            </CardContent>
          </Card>
        )}

      {dialog?.kind === "edit" && (
        <FacultyEditorDialog
          key={dialog.faculty.faculty_id}
          faculty={dialog.faculty}
          isSaving={updateFaculty.isPending}
          onClose={() => setDialog(null)}
          onSubmit={(payload) =>
            updateFaculty.mutate({
              facultyId: dialog.faculty.faculty_id,
              payload,
            })
          }
        />
      )}
      {dialog?.kind === "deactivate" && (
        <DeactivateFacultyDialog
          faculty={dialog.faculty}
          isDeactivating={deactivateFaculty.isPending}
          onClose={() => setDialog(null)}
          onConfirm={() =>
            deactivateFaculty.mutate(dialog.faculty.faculty_id)
          }
        />
      )}
    </div>
  );
}

function FacultyEditorDialog({
  faculty,
  isSaving,
  onClose,
  onSubmit,
}: {
  faculty: AdminFaculty;
  isSaving: boolean;
  onClose: () => void;
  onSubmit: (payload: UpdateFacultyInput) => void;
}) {
  const [fullName, setFullName] = useState(faculty.full_name);
  const [employeeId, setEmployeeId] = useState(faculty.employee_id ?? "");
  const [designation, setDesignation] = useState(faculty.designation ?? "");
  const [isActive, setIsActive] = useState(faculty.is_active);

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
        aria-labelledby="faculty-edit-title"
        className="my-auto w-full max-w-xl rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="flex items-start justify-between border-b border-border px-6 py-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">
              Institution
            </p>
            <h3 id="faculty-edit-title" className="mt-1 text-lg font-semibold">
              Edit {faculty.role === "hod" ? "HOD" : "faculty"} details
            </h3>
            <p className="mt-1 text-sm text-muted-foreground">
              {faculty.college_id} · {faculty.department_name}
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
            const normalizedName = fullName.trim();
            const normalizedEmployeeId = employeeId.trim();
            if (normalizedName.length < 2) {
              toast.error("Name must contain at least 2 characters.");
              return;
            }
            if (
              (faculty.role === "faculty" || faculty.employee_id !== null) &&
              normalizedEmployeeId.length < 2
            ) {
              toast.error("Employee ID must contain at least 2 characters.");
              return;
            }
            if (
              normalizedEmployeeId &&
              normalizedEmployeeId.length < 2
            ) {
              toast.error("Employee ID must contain at least 2 characters.");
              return;
            }
            if (!normalizedEmployeeId && designation.trim()) {
              toast.error("Enter an employee ID to save a designation.");
              return;
            }
            onSubmit({
              full_name: normalizedName,
              employee_id: normalizedEmployeeId || null,
              designation: designation.trim() || null,
              is_active: isActive,
            });
          }}
        >
          <div className="space-y-2">
            <label htmlFor="faculty-full-name" className="text-sm font-medium">
              Full name
            </label>
            <Input
              id="faculty-full-name"
              autoFocus
              required
              minLength={2}
              maxLength={150}
              value={fullName}
              onChange={(event) => setFullName(event.target.value)}
              disabled={isSaving}
            />
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <label
                htmlFor="faculty-employee-id"
                className="text-sm font-medium"
              >
                Employee ID
              </label>
              <Input
                id="faculty-employee-id"
                required={
                  faculty.role === "faculty" || faculty.employee_id !== null
                }
                minLength={
                  faculty.role === "faculty" || faculty.employee_id !== null
                    ? 2
                    : undefined
                }
                maxLength={50}
                value={employeeId}
                onChange={(event) => setEmployeeId(event.target.value)}
                disabled={isSaving}
              />
            </div>
            <div className="space-y-2">
              <label
                htmlFor="faculty-designation"
                className="text-sm font-medium"
              >
                Designation
              </label>
              <Input
                id="faculty-designation"
                maxLength={100}
                placeholder="e.g. Assistant Professor"
                value={designation}
                onChange={(event) => setDesignation(event.target.value)}
                disabled={isSaving}
              />
            </div>
          </div>
          <div className="space-y-2">
            <label htmlFor="faculty-status" className="text-sm font-medium">
              Account status
            </label>
            <select
              id="faculty-status"
              className={SelectClassName()}
              value={isActive ? "active" : "inactive"}
              onChange={(event) => setIsActive(event.target.value === "active")}
              disabled={isSaving}
            >
              <option value="active">Active</option>
              <option value="inactive">Inactive</option>
            </select>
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
                <Pencil className="h-4 w-4" />
              )}
              <span>{isSaving ? "Saving..." : "Save changes"}</span>
            </Button>
          </div>
        </form>
      </section>
    </div>
  );
}

function DeactivateFacultyDialog({
  faculty,
  isDeactivating,
  onClose,
  onConfirm,
}: {
  faculty: AdminFaculty;
  isDeactivating: boolean;
  onClose: () => void;
  onConfirm: () => void;
}) {
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4 backdrop-blur-sm">
      <section
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="deactivate-faculty-title"
        aria-describedby="deactivate-faculty-description"
        className="w-full max-w-md rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="p-6">
          <div className="mb-4 flex h-11 w-11 items-center justify-center rounded-full bg-red-50 text-red-600">
            <AlertTriangle className="h-5 w-5" />
          </div>
          <h3
            id="deactivate-faculty-title"
            className="text-lg font-semibold"
          >
            Delete {faculty.full_name}?
          </h3>
          <p
            id="deactivate-faculty-description"
            className="mt-2 text-sm leading-6 text-muted-foreground"
          >
            This deactivates the account but preserves its staff details,
            assignments, and permission history. You can reactivate it later
            by editing its status.
          </p>
        </div>
        <div className="flex flex-col-reverse gap-2 border-t border-border bg-muted/30 px-6 py-4 sm:flex-row sm:justify-end">
          <Button
            variant="outline"
            onClick={onClose}
            disabled={isDeactivating}
          >
            Cancel
          </Button>
          <Button
            variant="destructive"
            onClick={onConfirm}
            disabled={isDeactivating}
          >
            {isDeactivating ? (
              <LoaderCircle className="h-4 w-4 animate-spin" />
            ) : (
              <Trash2 className="h-4 w-4" />
            )}
            <span>
              {isDeactivating ? "Deleting..." : "Delete account"}
            </span>
          </Button>
        </div>
      </section>
    </div>
  );
}
