import { useEffect, useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  AlertTriangle,
  Building2,
  CheckCircle2,
  Download,
  FileSpreadsheet,
  LoaderCircle,
  Pencil,
  Plus,
  Power,
  RefreshCw,
  Search,
  Shield,
  Upload,
  UserRound,
  Users,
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
import type {
  AdminFaculty,
  BulkImportFacultyResponse,
  CreateFacultyInput,
  Department,
  UpdateFacultyInput,
} from "@/types/api";

type FacultyDialog =
  | { kind: "create" }
  | { kind: "bulk-import" }
  | { kind: "edit"; faculty: AdminFaculty }
  | { kind: "change-department"; faculty: AdminFaculty }
  | { kind: "change-role"; faculty: AdminFaculty }
  | { kind: "toggle-status"; faculty: AdminFaculty }
  | null;

const MAX_BULK_FILE_BYTES = 5 * 1024 * 1024;
const SAMPLE_FACULTY_CSV = [
  "employee_id,full_name,department_code,role,designation,password",
  "EMP101,Dr. Mira Shah,CSE,faculty,Assistant Professor,SecurePass123!",
  "HOD101,Dr. Ravi Kumar,CSE,hod,Head of Department,SecurePass456!",
].join("\n");

type RoleFilter = "all" | "faculty" | "hod";
type StatusFilter = "all" | "active" | "inactive";

const COLLEGE_ID_PATTERN = /^[A-Za-z0-9._-]+$/;

const SELECT_CLASS =
  "h-10 w-full rounded-lg border border-input bg-card px-3 text-sm text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring disabled:cursor-not-allowed disabled:opacity-50";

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

export function FacultyPage() {
  const queryClient = useQueryClient();
  const [departmentId, setDepartmentId] = useState("");
  const [roleFilter, setRoleFilter] = useState<RoleFilter>("all");
  const [statusFilter, setStatusFilter] = useState<StatusFilter>("all");
  const [search, setSearch] = useState("");
  const [dialog, setDialog] = useState<FacultyDialog>(null);

  const apiFilters = useMemo(
    () => ({
      ...(departmentId ? { department_id: departmentId } : {}),
      ...(roleFilter !== "all" ? { role: roleFilter } : {}),
    }),
    [departmentId, roleFilter]
  );

  const departmentQuery = useQuery({
    queryKey: ["departments"],
    queryFn: endpoints.academic.departments,
  });
  const facultyQuery = useQuery({
    queryKey: ["admin-faculty", apiFilters],
    queryFn: () => endpoints.faculty.list(apiFilters),
  });

  const invalidateRelated = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ["admin-faculty"] }),
      queryClient.invalidateQueries({ queryKey: ["departments"] }),
      queryClient.invalidateQueries({ queryKey: ["dashboard", "admin"] }),
      queryClient.invalidateQueries({ queryKey: ["faculty-assignments"] }),
    ]);
  };

  const createFaculty = useMutation({
    mutationFn: endpoints.faculty.create,
    onSuccess: async (result) => {
      toast.success(result.message);
      setDialog(null);
      await invalidateRelated();
    },
    onError: (error) => toast.error(error.message),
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
      toast.success("Staff profile updated successfully.");
      setDialog(null);
      await invalidateRelated();
    },
    onError: (error) => toast.error(error.message),
  });

  const changeDepartment = useMutation({
    mutationFn: ({
      facultyId,
      targetDepartmentId,
    }: {
      facultyId: string;
      targetDepartmentId: string;
    }) => endpoints.faculty.changeDepartment(facultyId, targetDepartmentId),
    onSuccess: async (updated) => {
      toast.success(
        `${updated.full_name} moved to ${updated.department_name ?? "new department"}.`
      );
      setDialog(null);
      await invalidateRelated();
    },
    onError: (error) => toast.error(error.message),
  });

  const changeRole = useMutation({
    mutationFn: ({
      facultyId,
      role,
    }: {
      facultyId: string;
      role: "faculty" | "hod";
    }) => endpoints.faculty.changeRole(facultyId, role),
    onSuccess: async (updated) => {
      toast.success(
        updated.role === "hod"
          ? `${updated.full_name} assigned as HOD.`
          : `${updated.full_name} changed to Faculty.`
      );
      setDialog(null);
      await invalidateRelated();
    },
    onError: (error) => toast.error(error.message),
  });

  const toggleStatus = useMutation({
    mutationFn: ({
      facultyId,
      is_active,
    }: {
      facultyId: string;
      is_active: boolean;
    }) => endpoints.faculty.setStatus(facultyId, is_active),
    onSuccess: async (updated) => {
      toast.success(
        updated.is_active
          ? `${updated.full_name} account activated.`
          : `${updated.full_name} account deactivated.`
      );
      setDialog(null);
      await invalidateRelated();
    },
    onError: (error) => toast.error(error.message),
  });

  const departments = departmentQuery.data ?? [];
  const staff = facultyQuery.data ?? [];
  const hodCount = staff.filter((item) => item.role === "hod").length;
  const facultyOnlyCount = staff.length - hodCount;

  const visibleStaff = useMemo(() => {
    const normalizedSearch = search.trim().toLocaleLowerCase();
    return staff.filter((record) => {
      if (statusFilter === "active" && !record.is_active) return false;
      if (statusFilter === "inactive" && record.is_active) return false;
      if (!normalizedSearch) return true;
      const sectionsText = (record.assigned_sections ?? [])
        .map((s) => `${s.section_name} ${s.academic_year_name}`)
        .join(" ");
      return [
        record.full_name,
        record.college_id,
        record.employee_id,
        record.designation,
        record.department_name,
        record.role,
        sectionsText,
      ]
        .join(" ")
        .toLocaleLowerCase()
        .includes(normalizedSearch);
    });
  }, [staff, search, statusFilter]);

  const hasFilters =
    Boolean(departmentId) ||
    roleFilter !== "all" ||
    statusFilter !== "all" ||
    Boolean(search.trim());
  const hideMetric = facultyQuery.isLoading || (facultyQuery.isError && !facultyQuery.data);

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Institution"
        title="Faculty & HODs"
        description="Create staff accounts, edit profiles, change departments, and manage HOD responsibilities."
        actions={
          <>
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => {
                void departmentQuery.refetch();
                void facultyQuery.refetch();
              }}
              disabled={departmentQuery.isFetching || facultyQuery.isFetching}
            >
              <RefreshCw
                className={`h-3.5 w-3.5 ${
                  facultyQuery.isFetching ? "animate-spin" : ""
                }`}
              />
              <span>Refresh</span>
            </Button>
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => setDialog({ kind: "bulk-import" })}
            >
              <Upload className="h-4 w-4" />
              <span>Bulk upload</span>
            </Button>
            <Button
              type="button"
              size="sm"
              onClick={() => setDialog({ kind: "create" })}
            >
              <Plus className="h-4 w-4" />
              <span>Add faculty / HOD</span>
            </Button>
          </>
        }
      />

      <div className="grid gap-4 sm:grid-cols-3">
        <Card>
          <CardContent className="flex items-center justify-between p-5">
            <div>
              <p className="text-sm font-medium text-muted-foreground">
                Loaded staff
              </p>
              <p className="mt-1 text-3xl font-bold tracking-tight">
                {hideMetric ? "—" : staff.length}
              </p>
            </div>
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-primary/10 text-primary">
              <Users className="h-5 w-5" aria-hidden="true" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="flex items-center justify-between p-5">
            <div>
              <p className="text-sm font-medium text-muted-foreground">
                Faculty members
              </p>
              <p className="mt-1 text-3xl font-bold tracking-tight">
                {hideMetric ? "—" : facultyOnlyCount}
              </p>
            </div>
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-sky-50 text-sky-700">
              <UserRound className="h-5 w-5" aria-hidden="true" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="flex items-center justify-between p-5">
            <div>
              <p className="text-sm font-medium text-muted-foreground">HODs</p>
              <p className="mt-1 text-3xl font-bold tracking-tight">
                {hideMetric ? "—" : hodCount}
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
            <CardTitle>Staff directory</CardTitle>
            <CardDescription>
              Filter by department, role, status, or search by name, employee ID,
              or section.
            </CardDescription>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <select
              aria-label="Filter by department"
              className="h-9 rounded-lg border border-input bg-card px-3 text-xs text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
              value={departmentId}
              onChange={(event) => setDepartmentId(event.target.value)}
              disabled={departmentQuery.isLoading || departmentQuery.isError}
            >
              <option value="">All departments</option>
              {departments.map((department: Department) => (
                <option key={department.id} value={department.id}>
                  {department.name} ({department.code})
                </option>
              ))}
            </select>
            <select
              aria-label="Filter by role"
              className="h-9 rounded-lg border border-input bg-card px-3 text-xs text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
              value={roleFilter}
              onChange={(event) =>
                setRoleFilter(event.target.value as RoleFilter)
              }
            >
              <option value="all">All roles</option>
              <option value="faculty">Faculty</option>
              <option value="hod">HOD</option>
            </select>
            <div
              role="group"
              aria-label="Filter by status"
              className="inline-flex rounded-lg border bg-muted/40 p-0.5"
            >
              {(["all", "active", "inactive"] as const).map((value) => (
                <button
                  key={value}
                  type="button"
                  onClick={() => setStatusFilter(value)}
                  aria-pressed={statusFilter === value}
                  className={`rounded-md px-2.5 py-1 text-xs font-medium capitalize transition-colors ${
                    statusFilter === value
                      ? "bg-background text-foreground shadow-sm"
                      : "text-muted-foreground hover:text-foreground"
                  }`}
                >
                  {value}
                </button>
              ))}
            </div>
            <div className="relative w-full sm:w-56">
              <Search
                className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground"
                aria-hidden="true"
              />
              <Input
                aria-label="Search staff records"
                placeholder="Search name, emp ID..."
                className="h-9 pl-9 pr-8 text-xs"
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
          {facultyQuery.isLoading && (
            <div
              className="space-y-3"
              role="status"
              aria-busy="true"
              aria-label="Loading faculty and HOD records"
            >
              {Array.from({ length: 5 }).map((_, index) => (
                <Skeleton key={index} className="h-14 w-full rounded-lg" />
              ))}
            </div>
          )}

          {facultyQuery.isError && !facultyQuery.data && (
            <ErrorState
              title="Staff records could not be loaded"
              message={
                facultyQuery.error instanceof Error
                  ? facultyQuery.error.message
                  : "The faculty endpoint could not be reached."
              }
              onRetry={() => void facultyQuery.refetch()}
            />
          )}

          {!facultyQuery.isLoading &&
            facultyQuery.data &&
            visibleStaff.length === 0 && (
              <div className="space-y-3">
                <EmptyState
                  title={
                    staff.length === 0
                      ? "No faculty or HOD records found"
                      : "No matching records"
                  }
                  description={
                    staff.length === 0
                      ? "Add a faculty member or HOD to get started."
                      : "Try adjusting your search or filters."
                  }
                />
                {hasFilters && (
                  <div className="flex justify-center">
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      onClick={() => {
                        setDepartmentId("");
                        setRoleFilter("all");
                        setStatusFilter("all");
                        setSearch("");
                      }}
                    >
                      Clear filters
                    </Button>
                  </div>
                )}
              </div>
            )}

          {!facultyQuery.isLoading && visibleStaff.length > 0 && (
            <div className="overflow-x-auto">
              <table className="w-full min-w-[1040px] text-left text-sm">
                <thead>
                  <tr className="border-b border-border text-xs uppercase tracking-wide text-muted-foreground">
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Employee ID
                    </th>
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Name
                    </th>
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Designation
                    </th>
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Department
                    </th>
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Assigned sections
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
                  {visibleStaff.map((record) => {
                    const assignedSections = record.assigned_sections ?? [];
                    return (
                      <tr
                        key={record.faculty_id}
                        className="transition-colors hover:bg-muted/40"
                      >
                        <td className="px-3 py-4 font-mono text-xs">
                          {record.employee_id || "—"}
                        </td>
                        <td className="px-3 py-4">
                          <div className="flex items-center gap-3">
                            <span
                              className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-full ${
                                record.role === "hod"
                                  ? "bg-indigo-50 text-indigo-700"
                                  : "bg-primary/10 text-primary"
                              }`}
                            >
                              {record.role === "hod" ? (
                                <Shield className="h-4 w-4" aria-hidden="true" />
                              ) : (
                                <UserRound className="h-4 w-4" aria-hidden="true" />
                              )}
                            </span>
                            <div className="min-w-0">
                              <div className="flex items-center gap-2">
                                <p className="truncate font-medium text-foreground">
                                  {record.full_name}
                                </p>
                                <Badge
                                  variant="outline"
                                  className={
                                    record.role === "hod"
                                      ? "border-indigo-200 bg-indigo-50 text-indigo-700"
                                      : ""
                                  }
                                >
                                  {record.role === "hod" ? "HOD" : "Faculty"}
                                </Badge>
                              </div>
                              <p className="truncate text-xs text-muted-foreground">
                                {record.college_id}
                              </p>
                            </div>
                          </div>
                        </td>
                        <td className="px-3 py-4 text-muted-foreground">
                          {record.designation || "—"}
                        </td>
                        <td className="px-3 py-4 text-muted-foreground">
                          {record.department_name || "Unassigned"}
                        </td>
                        <td className="px-3 py-4">
                          {assignedSections.length === 0 ? (
                            <span className="text-xs text-muted-foreground">
                              Unassigned
                            </span>
                          ) : (
                            <div className="flex flex-wrap gap-1.5">
                              {assignedSections.map((sec) => (
                                <Badge
                                  key={sec.assignment_id}
                                  variant="outline"
                                  className="text-xs font-normal"
                                >
                                  {sec.section_name}
                                  {sec.academic_year_name
                                    ? ` · ${sec.academic_year_name}`
                                    : ""}
                                </Badge>
                              ))}
                            </div>
                          )}
                        </td>
                        <td className="px-3 py-4">
                          <Badge
                            className={
                              record.is_active
                                ? "bg-emerald-50 text-emerald-700 hover:bg-emerald-50"
                                : "bg-red-50 text-red-700 hover:bg-red-50"
                            }
                          >
                            {record.is_active ? "Active" : "Inactive"}
                          </Badge>
                        </td>
                        <td className="px-3 py-4">
                          <div className="flex justify-end gap-1">
                            <Button
                              type="button"
                              variant="ghost"
                              size="icon"
                              aria-label={`Edit profile for ${record.full_name}`}
                              title="Edit profile"
                              onClick={() =>
                                setDialog({ kind: "edit", faculty: record })
                              }
                            >
                              <Pencil className="h-4 w-4" />
                            </Button>
                            <Button
                              type="button"
                              variant="ghost"
                              size="icon"
                              aria-label={`Change department for ${record.full_name}`}
                              title="Change department"
                              onClick={() =>
                                setDialog({
                                  kind: "change-department",
                                  faculty: record,
                                })
                              }
                            >
                              <Building2 className="h-4 w-4" />
                            </Button>
                            <Button
                              type="button"
                              variant="ghost"
                              size="icon"
                              className="text-indigo-600 hover:bg-indigo-50 hover:text-indigo-700"
                              aria-label={
                                record.role === "hod"
                                  ? `Change HOD responsibility for ${record.full_name}`
                                  : `Assign HOD responsibility to ${record.full_name}`
                              }
                              title={
                                record.role === "hod"
                                  ? "Remove HOD role (change to Faculty)"
                                  : "Assign as HOD"
                              }
                              onClick={() =>
                                setDialog({
                                  kind: "change-role",
                                  faculty: record,
                                })
                              }
                            >
                              <Shield className="h-4 w-4" />
                            </Button>
                            <Button
                              type="button"
                              variant="ghost"
                              size="icon"
                              className={
                                record.is_active
                                  ? "text-amber-600 hover:bg-amber-50 hover:text-amber-700"
                                  : "text-emerald-600 hover:bg-emerald-50 hover:text-emerald-700"
                              }
                              aria-label={
                                record.is_active
                                  ? `Deactivate ${record.full_name}`
                                  : `Activate ${record.full_name}`
                              }
                              title={
                                record.is_active
                                  ? "Deactivate account"
                                  : "Activate account"
                              }
                              onClick={() =>
                                setDialog({
                                  kind: "toggle-status",
                                  faculty: record,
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
                Showing {visibleStaff.length} of {staff.length} staff records
              </p>
            </div>
          )}
        </CardContent>
      </Card>

      {dialog?.kind === "create" && (
        <CreateFacultyDialog
          key="create-faculty"
          departments={departments}
          isSaving={createFaculty.isPending}
          onClose={() => setDialog(null)}
          onSubmit={(payload) => createFaculty.mutate(payload)}
        />
      )}
      {dialog?.kind === "bulk-import" && (
        <BulkUploadFacultyDialog
          key="bulk-import-faculty"
          onClose={() => setDialog(null)}
          onImported={() => void invalidateRelated()}
        />
      )}
      {dialog?.kind === "edit" && (
        <FacultyEditorDialog
          key={dialog.faculty.faculty_id}
          faculty={dialog.faculty}
          departments={departments}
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
      {dialog?.kind === "change-department" && (
        <ChangeDepartmentDialog
          key={`dept-${dialog.faculty.faculty_id}`}
          faculty={dialog.faculty}
          departments={departments}
          isSaving={changeDepartment.isPending}
          onClose={() => setDialog(null)}
          onSubmit={(targetDepartmentId) =>
            changeDepartment.mutate({
              facultyId: dialog.faculty.faculty_id,
              targetDepartmentId,
            })
          }
        />
      )}
      {dialog?.kind === "change-role" && (
        <ChangeRoleDialog
          faculty={dialog.faculty}
          isSaving={changeRole.isPending}
          onClose={() => setDialog(null)}
          onConfirm={() =>
            changeRole.mutate({
              facultyId: dialog.faculty.faculty_id,
              role: dialog.faculty.role === "hod" ? "faculty" : "hod",
            })
          }
        />
      )}
      {dialog?.kind === "toggle-status" && (
        <ToggleFacultyStatusDialog
          faculty={dialog.faculty}
          isSaving={toggleStatus.isPending}
          onClose={() => setDialog(null)}
          onConfirm={() =>
            toggleStatus.mutate({
              facultyId: dialog.faculty.faculty_id,
              is_active: !dialog.faculty.is_active,
            })
          }
        />
      )}
    </div>
  );
}

function CreateFacultyDialog({
  departments,
  isSaving,
  onClose,
  onSubmit,
}: {
  departments: Department[];
  isSaving: boolean;
  onClose: () => void;
  onSubmit: (payload: CreateFacultyInput) => void;
}) {
  const [fullName, setFullName] = useState("");
  const [employeeId, setEmployeeId] = useState("");
  const [designation, setDesignation] = useState("");
  const [role, setRole] = useState<"faculty" | "hod">("faculty");
  const [departmentId, setDepartmentId] = useState("");
  const [password, setPassword] = useState("");
  const [errors, setErrors] = useState<Record<string, string>>({});

  useEscapeToClose(!isSaving, onClose);

  const clearError = (key: string) =>
    setErrors((prev) => {
      if (!prev[key]) return prev;
      const next = { ...prev };
      delete next[key];
      return next;
    });

  const handleSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    const normalizedName = fullName.trim();
    const normalizedEmployeeId = employeeId.trim();
    const nextErrors: Record<string, string> = {};

    if (normalizedEmployeeId.length < 2 || normalizedEmployeeId.length > 50) {
      nextErrors.employeeId = "Employee ID must be 2–50 characters.";
    } else if (!COLLEGE_ID_PATTERN.test(normalizedEmployeeId)) {
      nextErrors.employeeId =
        "Use only letters, numbers, dots, underscores, or hyphens.";
    }
    if (normalizedName.length < 2 || normalizedName.length > 150) {
      nextErrors.fullName = "Full name must be 2–150 characters.";
    }
    if (!departmentId) {
      nextErrors.departmentId = "Select a department.";
    }
    if (password.length < 8) {
      nextErrors.password = "Password must be at least 8 characters.";
    }

    setErrors(nextErrors);
    if (Object.keys(nextErrors).length > 0) return;

    onSubmit({
      full_name: normalizedName,
      password,
      role,
      department_id: departmentId,
      employee_id: normalizedEmployeeId,
      designation: designation.trim() || null,
    });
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
        aria-labelledby="create-faculty-title"
        className="my-auto w-full max-w-2xl rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="flex items-start justify-between border-b border-border px-6 py-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">
              Institution
            </p>
            <h3 id="create-faculty-title" className="mt-1 text-lg font-semibold">
              Add faculty / HOD
            </h3>
            <p className="mt-1 text-sm text-muted-foreground">
              Provision a faculty or Head of Department account.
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

        <form noValidate className="space-y-4 px-6 py-5" onSubmit={handleSubmit}>
          <div className="space-y-2">
            <Label htmlFor="new-faculty-employee-id">Employee ID</Label>
            <Input
              id="new-faculty-employee-id"
              autoFocus
              maxLength={50}
              autoComplete="off"
              value={employeeId}
              onChange={(event) => {
                setEmployeeId(event.target.value);
                clearError("employeeId");
              }}
              disabled={isSaving}
            />
            {errors.employeeId ? (
              <p role="alert" className="text-xs font-medium text-red-600">
                {errors.employeeId}
              </p>
            ) : (
              <p className="text-xs text-muted-foreground">
                Used as the staff member&apos;s sign-in ID.
              </p>
            )}
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <Label htmlFor="new-faculty-name">Full name</Label>
              <Input
                id="new-faculty-name"
                maxLength={150}
                value={fullName}
                onChange={(event) => {
                  setFullName(event.target.value);
                  clearError("fullName");
                }}
                disabled={isSaving}
              />
              {errors.fullName && (
                <p role="alert" className="text-xs font-medium text-red-600">
                  {errors.fullName}
                </p>
              )}
            </div>
            <div className="space-y-2">
              <Label htmlFor="new-faculty-designation">
                Designation <span className="text-muted-foreground">(optional)</span>
              </Label>
              <Input
                id="new-faculty-designation"
                maxLength={100}
                placeholder="e.g. Associate Professor"
                value={designation}
                onChange={(event) => setDesignation(event.target.value)}
                disabled={isSaving}
              />
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <Label htmlFor="new-faculty-department">Department</Label>
              <select
                id="new-faculty-department"
                className={SELECT_CLASS}
                value={departmentId}
                onChange={(event) => {
                  setDepartmentId(event.target.value);
                  clearError("departmentId");
                }}
                disabled={isSaving}
              >
                <option value="">Select department</option>
                {departments.map((dept) => (
                  <option key={dept.id} value={dept.id}>
                    {dept.name} ({dept.code})
                  </option>
                ))}
              </select>
              {errors.departmentId && (
                <p role="alert" className="text-xs font-medium text-red-600">
                  {errors.departmentId}
                </p>
              )}
            </div>
            <div className="space-y-2">
              <Label htmlFor="new-faculty-role">Role</Label>
              <select
                id="new-faculty-role"
                className={SELECT_CLASS}
                value={role}
                onChange={(event) =>
                  setRole(event.target.value as "faculty" | "hod")
                }
                disabled={isSaving}
              >
                <option value="faculty">Faculty</option>
                <option value="hod">HOD (Head of Department)</option>
              </select>
            </div>
          </div>

          {role === "hod" && (
            <p className="rounded-lg border border-indigo-200 bg-indigo-50 px-3 py-2 text-xs text-indigo-800">
              Assigning this account as HOD will change any existing HOD in the
              selected department back to Faculty.
            </p>
          )}

          <div className="space-y-2">
            <Label htmlFor="new-faculty-password">Password</Label>
            <Input
              id="new-faculty-password"
              type="password"
              autoComplete="new-password"
              minLength={8}
              value={password}
              onChange={(event) => {
                setPassword(event.target.value);
                clearError("password");
              }}
              disabled={isSaving}
            />
            {errors.password ? (
              <p role="alert" className="text-xs font-medium text-red-600">
                {errors.password}
              </p>
            ) : (
              <p className="text-xs text-muted-foreground">
                At least 8 characters.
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
              ) : (
                <Plus className="h-4 w-4" />
              )}
              <span>
                {isSaving
                  ? "Creating..."
                  : role === "hod"
                    ? "Create HOD"
                    : "Create faculty"}
              </span>
            </Button>
          </div>
        </form>
      </section>
    </div>
  );
}

function FacultyEditorDialog({
  faculty,
  departments,
  isSaving,
  onClose,
  onSubmit,
}: {
  faculty: AdminFaculty;
  departments: Department[];
  isSaving: boolean;
  onClose: () => void;
  onSubmit: (payload: UpdateFacultyInput) => void;
}) {
  const [fullName, setFullName] = useState(faculty.full_name);
  const [employeeId, setEmployeeId] = useState(faculty.employee_id ?? "");
  const [designation, setDesignation] = useState(faculty.designation ?? "");
  const [departmentId, setDepartmentId] = useState(faculty.department_id);
  const [isActive, setIsActive] = useState(faculty.is_active);
  const [error, setError] = useState<string | null>(null);

  useEscapeToClose(!isSaving, onClose);

  const deptChanged = departmentId !== faculty.department_id;

  const handleSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    const normalizedName = fullName.trim();
    const normalizedEmployeeId = employeeId.trim();

    if (normalizedName.length < 2) {
      setError("Name must contain at least 2 characters.");
      return;
    }
    if (
      (faculty.role === "faculty" || normalizedEmployeeId.length > 0) &&
      normalizedEmployeeId.length < 2
    ) {
      setError("Employee ID must contain at least 2 characters.");
      return;
    }
    if (!normalizedEmployeeId && designation.trim()) {
      setError("Enter an employee ID to save a designation.");
      return;
    }

    setError(null);
    onSubmit({
      full_name: normalizedName,
      employee_id: normalizedEmployeeId || null,
      designation: designation.trim() || null,
      department_id: departmentId,
      is_active: isActive,
    });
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
        aria-labelledby="faculty-edit-title"
        className="my-auto w-full max-w-xl rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="flex items-start justify-between border-b border-border px-6 py-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">
              {faculty.college_id}
            </p>
            <h3 id="faculty-edit-title" className="mt-1 text-lg font-semibold">
              Edit {faculty.role === "hod" ? "HOD" : "faculty"} profile
            </h3>
            <p className="mt-1 text-sm text-muted-foreground">
              Update profile details, department, or account status.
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

        <form noValidate className="space-y-4 px-6 py-5" onSubmit={handleSubmit}>
          <div className="space-y-2">
            <Label htmlFor="faculty-full-name">Full name</Label>
            <Input
              id="faculty-full-name"
              autoFocus
              maxLength={150}
              value={fullName}
              onChange={(event) => setFullName(event.target.value)}
              disabled={isSaving}
            />
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <Label htmlFor="faculty-employee-id">Employee ID</Label>
              <Input
                id="faculty-employee-id"
                maxLength={50}
                value={employeeId}
                onChange={(event) => setEmployeeId(event.target.value)}
                disabled={isSaving}
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="faculty-designation">Designation</Label>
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
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <Label htmlFor="faculty-department-edit">Department</Label>
              <select
                id="faculty-department-edit"
                className={SELECT_CLASS}
                value={departmentId}
                onChange={(event) => setDepartmentId(event.target.value)}
                disabled={isSaving}
              >
                {departments.map((dept) => (
                  <option key={dept.id} value={dept.id}>
                    {dept.name} ({dept.code})
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-2">
              <Label htmlFor="faculty-status">Account status</Label>
              <select
                id="faculty-status"
                className={SELECT_CLASS}
                value={isActive ? "active" : "inactive"}
                onChange={(event) => setIsActive(event.target.value === "active")}
                disabled={isSaving}
              >
                <option value="active">Active</option>
                <option value="inactive">Inactive</option>
              </select>
            </div>
          </div>

          {deptChanged && (
            <p className="rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-xs text-amber-800">
              Changing departments removes existing section assignments
              {faculty.role === "hod"
                ? " and resets this account's role from HOD to Faculty"
                : ""}
              .
            </p>
          )}

          {error && (
            <p role="alert" className="text-xs font-medium text-red-600">
              {error}
            </p>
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

function ChangeDepartmentDialog({
  faculty,
  departments,
  isSaving,
  onClose,
  onSubmit,
}: {
  faculty: AdminFaculty;
  departments: Department[];
  isSaving: boolean;
  onClose: () => void;
  onSubmit: (targetDepartmentId: string) => void;
}) {
  const [targetDepartmentId, setTargetDepartmentId] = useState(
    faculty.department_id
  );
  useEscapeToClose(!isSaving, onClose);
  const unchanged = targetDepartmentId === faculty.department_id;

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
        aria-labelledby="change-faculty-dept-title"
        className="w-full max-w-lg rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="flex items-start justify-between border-b border-border px-6 py-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">
              {faculty.employee_id || faculty.college_id}
            </p>
            <h3
              id="change-faculty-dept-title"
              className="mt-1 text-lg font-semibold"
            >
              Change department — {faculty.full_name}
            </h3>
            <p className="mt-1 text-sm text-muted-foreground">
              Currently assigned to {faculty.department_name || "Unassigned"}.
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
          className="space-y-4 px-6 py-5"
          onSubmit={(event) => {
            event.preventDefault();
            onSubmit(targetDepartmentId);
          }}
        >
          <div className="space-y-2">
            <Label htmlFor="transfer-faculty-dept">New department</Label>
            <select
              id="transfer-faculty-dept"
              className={SELECT_CLASS}
              value={targetDepartmentId}
              onChange={(event) => setTargetDepartmentId(event.target.value)}
              disabled={isSaving}
            >
              {departments.map((dept) => (
                <option key={dept.id} value={dept.id}>
                  {dept.name} ({dept.code})
                </option>
              ))}
            </select>
          </div>

          {!unchanged && (
            <p className="rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-xs text-amber-800">
              Any section assignments in{" "}
              {faculty.department_name || "the previous department"} will be
              removed
              {faculty.role === "hod"
                ? " and HOD responsibility will be reset to Faculty"
                : ""}
              .
            </p>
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
            <Button type="submit" disabled={isSaving || unchanged}>
              {isSaving ? (
                <LoaderCircle className="h-4 w-4 animate-spin" />
              ) : (
                <Building2 className="h-4 w-4" />
              )}
              <span>{isSaving ? "Moving..." : "Change department"}</span>
            </Button>
          </div>
        </form>
      </section>
    </div>
  );
}

function ChangeRoleDialog({
  faculty,
  isSaving,
  onClose,
  onConfirm,
}: {
  faculty: AdminFaculty;
  isSaving: boolean;
  onClose: () => void;
  onConfirm: () => void;
}) {
  const promotingToHod = faculty.role !== "hod";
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
        aria-labelledby="change-role-title"
        aria-describedby="change-role-description"
        className="w-full max-w-md rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="p-6">
          <div className="mb-4 flex h-11 w-11 items-center justify-center rounded-full bg-indigo-50 text-indigo-700">
            <Shield className="h-5 w-5" aria-hidden="true" />
          </div>
          <h3 id="change-role-title" className="text-lg font-semibold">
            {promotingToHod
              ? `Assign ${faculty.full_name} as HOD?`
              : `Remove HOD responsibility from ${faculty.full_name}?`}
          </h3>
          <p
            id="change-role-description"
            className="mt-2 text-sm leading-6 text-muted-foreground"
          >
            {promotingToHod
              ? `This promotes ${faculty.full_name} to Head of Department for ${faculty.department_name || "their department"}. Any previous HOD in that department will revert to Faculty.`
              : `This changes ${faculty.full_name}'s role back to Faculty while keeping their department and section assignments intact.`}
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
          <Button type="button" onClick={onConfirm} disabled={isSaving}>
            {isSaving ? (
              <LoaderCircle className="h-4 w-4 animate-spin" />
            ) : (
              <Shield className="h-4 w-4" />
            )}
            <span>
              {isSaving
                ? "Updating..."
                : promotingToHod
                  ? "Assign as HOD"
                  : "Change to Faculty"}
            </span>
          </Button>
        </div>
      </section>
    </div>
  );
}

function ToggleFacultyStatusDialog({
  faculty,
  isSaving,
  onClose,
  onConfirm,
}: {
  faculty: AdminFaculty;
  isSaving: boolean;
  onClose: () => void;
  onConfirm: () => void;
}) {
  const isCurrentlyActive = faculty.is_active;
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
        aria-labelledby="toggle-faculty-title"
        aria-describedby="toggle-faculty-description"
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
          <h3 id="toggle-faculty-title" className="text-lg font-semibold">
            {isCurrentlyActive ? "Deactivate" : "Activate"} {faculty.full_name}?
          </h3>
          <p
            id="toggle-faculty-description"
            className="mt-2 text-sm leading-6 text-muted-foreground"
          >
            {isCurrentlyActive
              ? "Deactivating disables sign-in, removes active section assignments (so replacement faculty can be assigned), and clears push tokens while keeping history intact."
              : "Reactivating restores sign-in access for this account."}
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
                  ? "Deactivate account"
                  : "Activate account"}
            </span>
          </Button>
        </div>
      </section>
    </div>
  );
}

function readFacultyFileAsBase64(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const result = typeof reader.result === "string" ? reader.result : "";
      const commaIndex = result.indexOf(",");
      resolve(commaIndex >= 0 ? result.slice(commaIndex + 1) : result);
    };
    reader.onerror = () => reject(new Error("Could not read the selected file."));
    reader.readAsDataURL(file);
  });
}

function downloadSampleFacultyCsvTemplate() {
  const blob = new Blob([SAMPLE_FACULTY_CSV], {
    type: "text/csv;charset=utf-8;",
  });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = "edupass-faculty-template.csv";
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}

function BulkUploadFacultyDialog({
  onClose,
  onImported,
}: {
  onClose: () => void;
  onImported: () => void;
}) {
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [fileError, setFileError] = useState<string | null>(null);
  const [summary, setSummary] = useState<BulkImportFacultyResponse | null>(
    null
  );

  const importMutation = useMutation({
    mutationFn: endpoints.faculty.bulkImport,
    onSuccess: (result) => {
      setSummary(result);
      if (result.created > 0) {
        onImported();
        toast.success(
          `Imported ${result.created} of ${result.total} staff account${result.total === 1 ? "" : "s"}.`
        );
      } else {
        toast.error("No accounts were imported. Review the row errors below.");
      }
    },
    onError: (error) => toast.error(error.message),
  });

  useEscapeToClose(!importMutation.isPending, onClose);

  const handleFileChange = (event: React.ChangeEvent<HTMLInputElement>) => {
    setSummary(null);
    const file = event.target.files?.[0] ?? null;
    if (!file) {
      setSelectedFile(null);
      setFileError(null);
      return;
    }
    const lowerName = file.name.toLowerCase();
    if (!lowerName.endsWith(".csv") && !lowerName.endsWith(".xlsx")) {
      setSelectedFile(null);
      setFileError("Please choose a .csv or .xlsx Excel file.");
      return;
    }
    if (file.size === 0) {
      setSelectedFile(null);
      setFileError("The selected file is empty.");
      return;
    }
    if (file.size > MAX_BULK_FILE_BYTES) {
      setSelectedFile(null);
      setFileError("File size must not exceed 5 MB.");
      return;
    }
    setSelectedFile(file);
    setFileError(null);
  };

  const handleUpload = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!selectedFile) {
      setFileError("Select a .csv or .xlsx file first.");
      return;
    }
    try {
      const base64 = await readFacultyFileAsBase64(selectedFile);
      importMutation.mutate({
        filename: selectedFile.name,
        content_base64: base64,
      });
    } catch (error) {
      setFileError(
        error instanceof Error ? error.message : "Failed to read file."
      );
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center overflow-y-auto bg-slate-950/50 p-4 backdrop-blur-sm"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !importMutation.isPending) {
          onClose();
        }
      }}
    >
      <section
        role="dialog"
        aria-modal="true"
        aria-labelledby="bulk-import-faculty-title"
        className="my-auto w-full max-w-3xl rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="flex items-start justify-between border-b border-border px-6 py-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">
              Institution · Faculty &amp; HODs
            </p>
            <h3
              id="bulk-import-faculty-title"
              className="mt-1 text-lg font-semibold"
            >
              Bulk upload faculty &amp; HODs
            </h3>
            <p className="mt-1 text-sm text-muted-foreground">
              Upload an Excel (.xlsx) or CSV (.csv) sheet to create multiple
              faculty or HOD accounts at once (up to 500 rows, max 5 MB).
            </p>
          </div>
          <Button
            type="button"
            variant="ghost"
            size="icon"
            aria-label="Close dialog"
            onClick={onClose}
            disabled={importMutation.isPending}
          >
            <X className="h-4 w-4" />
          </Button>
        </div>

        <form className="space-y-5 px-6 py-5" onSubmit={(e) => void handleUpload(e)}>
          <div className="space-y-3 rounded-xl border border-border bg-muted/30 p-4">
            <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
              <div className="flex items-center gap-2 text-sm font-medium text-foreground">
                <FileSpreadsheet className="h-4 w-4 text-primary" aria-hidden="true" />
                <span>Recommended column format</span>
              </div>
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={downloadSampleFacultyCsvTemplate}
              >
                <Download className="h-4 w-4" />
                <span>Download sample CSV</span>
              </Button>
            </div>
            <div className="overflow-x-auto rounded-lg border border-border bg-card">
              <table className="w-full min-w-[600px] text-left text-xs">
                <thead className="bg-muted/60 text-muted-foreground">
                  <tr>
                    <th scope="col" className="px-2.5 py-2 font-mono font-semibold">
                      employee_id*
                    </th>
                    <th scope="col" className="px-2.5 py-2 font-mono font-semibold">
                      full_name*
                    </th>
                    <th scope="col" className="px-2.5 py-2 font-mono font-semibold">
                      department_code*
                    </th>
                    <th scope="col" className="px-2.5 py-2 font-mono font-semibold">
                      role
                    </th>
                    <th scope="col" className="px-2.5 py-2 font-mono font-semibold">
                      designation
                    </th>
                    <th scope="col" className="px-2.5 py-2 font-mono font-semibold">
                      password*
                    </th>
                  </tr>
                </thead>
                <tbody>
                  <tr className="border-t border-border text-muted-foreground">
                    <td className="px-2.5 py-2 font-mono">EMP101</td>
                    <td className="px-2.5 py-2">Dr. Mira Shah</td>
                    <td className="px-2.5 py-2 font-mono">CSE</td>
                    <td className="px-2.5 py-2">faculty</td>
                    <td className="px-2.5 py-2">Assistant Professor</td>
                    <td className="px-2.5 py-2 font-mono">SecurePass123!</td>
                  </tr>
                </tbody>
              </table>
            </div>
            <p className="text-xs text-muted-foreground">
              Required columns are marked with *. Employee ID is used as the
              login ID, <code>role</code> accepts <code>faculty</code> (default)
              or <code>hod</code>, <code>designation</code> is optional, and
              password must be at least 8 characters.
            </p>
          </div>

          <div className="space-y-2">
            <Label htmlFor="bulk-faculty-file">Select CSV or Excel file</Label>
            <Input
              id="bulk-faculty-file"
              type="file"
              accept=".csv,.xlsx,text/csv,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
              onChange={handleFileChange}
              disabled={importMutation.isPending}
              className="cursor-pointer file:mr-3 file:rounded-md file:border-0 file:bg-primary/10 file:px-3 file:py-1 file:text-xs file:font-medium file:text-primary"
            />
            {selectedFile && !fileError && (
              <p className="text-xs text-muted-foreground">
                Selected:{" "}
                <span className="font-medium text-foreground">
                  {selectedFile.name}
                </span>{" "}
                ({Math.max(1, Math.round(selectedFile.size / 1024))} KB)
              </p>
            )}
            {fileError && (
              <p role="alert" className="text-xs font-medium text-red-600">
                {fileError}
              </p>
            )}
          </div>

          {summary && (
            <div className="space-y-3 rounded-xl border border-border p-4">
              <div className="flex flex-wrap items-center gap-2">
                <Badge variant="outline">Total: {summary.total}</Badge>
                <Badge className="bg-emerald-50 text-emerald-700 hover:bg-emerald-50">
                  Created: {summary.created}
                </Badge>
                <Badge
                  className={
                    summary.failed > 0
                      ? "bg-red-50 text-red-700 hover:bg-red-50"
                      : "bg-slate-100 text-slate-700 hover:bg-slate-100"
                  }
                >
                  Failed: {summary.failed}
                </Badge>
              </div>
              <div className="max-h-56 overflow-y-auto rounded-lg border border-border">
                <table className="w-full text-left text-xs">
                  <thead className="sticky top-0 bg-muted/90 text-muted-foreground">
                    <tr>
                      <th scope="col" className="px-3 py-2 font-semibold">Row</th>
                      <th scope="col" className="px-3 py-2 font-semibold">Employee ID</th>
                      <th scope="col" className="px-3 py-2 font-semibold">Name</th>
                      <th scope="col" className="px-3 py-2 font-semibold">Status</th>
                      <th scope="col" className="px-3 py-2 font-semibold">Message</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-border">
                    {summary.results.map((item) => (
                      <tr key={`${item.row_number}-${item.employee_id}`}>
                        <td className="px-3 py-2 font-mono">{item.row_number}</td>
                        <td className="px-3 py-2 font-mono">{item.employee_id || "—"}</td>
                        <td className="px-3 py-2">{item.full_name || "—"}</td>
                        <td className="px-3 py-2">
                          <Badge
                            className={
                              item.status === "created"
                                ? "bg-emerald-50 text-emerald-700 hover:bg-emerald-50"
                                : "bg-red-50 text-red-700 hover:bg-red-50"
                            }
                          >
                            {item.status}
                          </Badge>
                        </td>
                        <td className="px-3 py-2 text-muted-foreground">
                          {item.message}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          <div className="flex flex-col-reverse gap-2 border-t border-border pt-4 sm:flex-row sm:justify-end">
            <Button
              type="button"
              variant="outline"
              onClick={onClose}
              disabled={importMutation.isPending}
            >
              {summary ? "Close" : "Cancel"}
            </Button>
            <Button
              type="submit"
              disabled={!selectedFile || importMutation.isPending}
            >
              {importMutation.isPending ? (
                <LoaderCircle className="h-4 w-4 animate-spin" />
              ) : (
                <Upload className="h-4 w-4" />
              )}
              <span>
                {importMutation.isPending
                  ? "Uploading..."
                  : "Upload & import staff"}
              </span>
            </Button>
          </div>
        </form>
      </section>
    </div>
  );
}
