import { useEffect, useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  AlertTriangle,
  ArrowRightLeft,
  CheckCircle2,
  Layers,
  LoaderCircle,
  RefreshCw,
  Search,
  UserCheck,
  UserRound,
  UserRoundMinus,
  UserRoundPlus,
  X,
} from "lucide-react";
import { toast } from "sonner";
import {
  EmptyState,
  ErrorState,
  MetricCard,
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
  AcademicYear,
  Department,
  FacultySectionAssignmentRow,
} from "@/types/api";

type DialogState =
  | { kind: "assign"; row: FacultySectionAssignmentRow }
  | { kind: "change"; row: FacultySectionAssignmentRow }
  | { kind: "remove"; row: FacultySectionAssignmentRow }
  | null;

type StatusFilter = "all" | "assigned" | "unassigned";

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

export function FacultyAssignmentsPage() {
  const queryClient = useQueryClient();
  const [departmentId, setDepartmentId] = useState("");
  const [academicYearId, setAcademicYearId] = useState("");
  const [statusFilter, setStatusFilter] = useState<StatusFilter>("all");
  const [search, setSearch] = useState("");
  const [dialog, setDialog] = useState<DialogState>(null);

  const departmentsQuery = useQuery({
    queryKey: ["departments"],
    queryFn: endpoints.academic.departments,
  });
  const yearsQuery = useQuery({
    queryKey: ["academic-years"],
    queryFn: endpoints.academic.academicYears,
  });
  const assignmentsQuery = useQuery({
    queryKey: ["faculty-assignments", departmentId, academicYearId],
    queryFn: () =>
      endpoints.facultyAssignments.list({
        ...(departmentId ? { department_id: departmentId } : {}),
        ...(academicYearId ? { academic_year_id: academicYearId } : {}),
      }),
  });

  const invalidateRelated = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ["faculty-assignments"] }),
      queryClient.invalidateQueries({ queryKey: ["faculty-assignment-options"] }),
      queryClient.invalidateQueries({ queryKey: ["admin-faculty"] }),
      queryClient.invalidateQueries({ queryKey: ["dashboard", "admin"] }),
    ]);
  };

  const assignMutation = useMutation({
    mutationFn: endpoints.facultyAssignments.assign,
    onSuccess: async (result) => {
      toast.success(result.message);
      setDialog(null);
      await invalidateRelated();
    },
    onError: (error) => toast.error(error.message),
  });

  const changeMutation = useMutation({
    mutationFn: ({
      assignmentId,
      facultyId,
    }: {
      assignmentId: string;
      facultyId: string;
    }) => endpoints.facultyAssignments.change(assignmentId, facultyId),
    onSuccess: async (result) => {
      toast.success(result.message);
      setDialog(null);
      await invalidateRelated();
    },
    onError: (error) => toast.error(error.message),
  });

  const removeMutation = useMutation({
    mutationFn: endpoints.facultyAssignments.revoke,
    onSuccess: async (result) => {
      toast.success(result.message);
      setDialog(null);
      await invalidateRelated();
    },
    onError: (error) => toast.error(error.message),
  });

  const departments = departmentsQuery.data ?? [];
  const academicYears = yearsQuery.data ?? [];
  const rows = assignmentsQuery.data ?? [];

  const assignedCount = rows.filter(
    (r) => r.assignment_status === "assigned"
  ).length;
  const unassignedCount = rows.length - assignedCount;

  const visibleRows = useMemo(() => {
    const normalized = search.trim().toLocaleLowerCase();
    return rows.filter((row) => {
      if (statusFilter !== "all" && row.assignment_status !== statusFilter) {
        return false;
      }
      if (!normalized) return true;
      return [
        row.faculty_name,
        row.faculty_college_id,
        row.employee_id,
        row.department_name,
        row.department_code,
        row.academic_year_name,
        row.section_name,
      ]
        .join(" ")
        .toLocaleLowerCase()
        .includes(normalized);
    });
  }, [rows, statusFilter, search]);

  const hasFilters =
    Boolean(departmentId) ||
    Boolean(academicYearId) ||
    statusFilter !== "all" ||
    Boolean(search.trim());
  const hideMetric =
    assignmentsQuery.isLoading ||
    (assignmentsQuery.isError && !assignmentsQuery.data);

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Institution"
        title="Faculty Assignments"
        description="View section ownership across departments and assign, change, or remove faculty members."
        actions={
          <Button
            type="button"
            variant="outline"
            size="sm"
            onClick={() => {
              void departmentsQuery.refetch();
              void yearsQuery.refetch();
              void assignmentsQuery.refetch();
            }}
            disabled={
              departmentsQuery.isFetching ||
              yearsQuery.isFetching ||
              assignmentsQuery.isFetching
            }
          >
            <RefreshCw
              className={`h-3.5 w-3.5 ${
                assignmentsQuery.isFetching ? "animate-spin" : ""
              }`}
            />
            <span>Refresh</span>
          </Button>
        }
      />

      <div className="grid gap-4 sm:grid-cols-3">
        <MetricCard
          label="Total sections"
          value={hideMetric ? "—" : rows.length}
          icon={Layers}
        />
        <MetricCard
          label="Assigned"
          value={hideMetric ? "—" : assignedCount}
          icon={UserCheck}
          accentClass="bg-emerald-50 text-emerald-700"
        />
        <MetricCard
          label="Unassigned"
          value={hideMetric ? "—" : unassignedCount}
          icon={AlertTriangle}
          accentClass="bg-amber-50 text-amber-700"
        />
      </div>

      <Card>
        <CardHeader className="gap-4 lg:flex-row lg:items-center lg:justify-between">
          <div className="space-y-1.5">
            <CardTitle>Section assignments</CardTitle>
            <CardDescription>
              Each section supports one assigned faculty member from the same
              department.
            </CardDescription>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <select
              aria-label="Filter by department"
              className="h-9 rounded-lg border border-input bg-card px-3 text-xs text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
              value={departmentId}
              onChange={(event) => setDepartmentId(event.target.value)}
              disabled={departmentsQuery.isLoading || departmentsQuery.isError}
            >
              <option value="">All departments</option>
              {departments.map((department: Department) => (
                <option key={department.id} value={department.id}>
                  {department.name} ({department.code})
                </option>
              ))}
            </select>
            <select
              aria-label="Filter by academic year"
              className="h-9 rounded-lg border border-input bg-card px-3 text-xs text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
              value={academicYearId}
              onChange={(event) => setAcademicYearId(event.target.value)}
              disabled={yearsQuery.isLoading || yearsQuery.isError}
            >
              <option value="">All academic years</option>
              {academicYears.map((year: AcademicYear) => (
                <option key={year.id} value={year.id}>
                  {year.name}
                  {year.is_active ? "" : " (Inactive)"}
                </option>
              ))}
            </select>
            <div
              role="group"
              aria-label="Filter by assignment status"
              className="inline-flex rounded-lg border bg-muted/40 p-0.5"
            >
              {(["all", "assigned", "unassigned"] as const).map((value) => (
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
            <div className="relative w-full sm:w-52">
              <Search
                className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground"
                aria-hidden="true"
              />
              <Input
                aria-label="Search faculty assignments"
                placeholder="Search faculty or section..."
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
          {assignmentsQuery.isLoading && (
            <div
              className="space-y-3"
              role="status"
              aria-busy="true"
              aria-label="Loading faculty assignments"
            >
              {Array.from({ length: 5 }).map((_, i) => (
                <Skeleton key={i} className="h-14 w-full rounded-lg" />
              ))}
            </div>
          )}

          {assignmentsQuery.isError && !assignmentsQuery.data && (
            <ErrorState
              title="Faculty assignments could not be loaded"
              message={
                assignmentsQuery.error instanceof Error
                  ? assignmentsQuery.error.message
                  : "The faculty assignments endpoint could not be reached."
              }
              onRetry={() => void assignmentsQuery.refetch()}
            />
          )}

          {!assignmentsQuery.isLoading &&
            assignmentsQuery.data &&
            visibleRows.length === 0 && (
              <div className="space-y-3">
                <EmptyState
                  title={
                    rows.length === 0
                      ? "No sections found"
                      : "No matching assignments"
                  }
                  description={
                    rows.length === 0
                      ? "Create departments, academic years, and sections first."
                      : "Try adjusting your filters or search query."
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
                        setAcademicYearId("");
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

          {!assignmentsQuery.isLoading && visibleRows.length > 0 && (
            <div className="overflow-x-auto">
              <table className="w-full min-w-[920px] text-left text-sm">
                <thead>
                  <tr className="border-b border-border text-xs uppercase tracking-wide text-muted-foreground">
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Faculty member
                    </th>
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Department
                    </th>
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Academic year
                    </th>
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Section
                    </th>
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Assignment status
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
                  {visibleRows.map((row) => {
                    const isAssigned = row.assignment_status === "assigned";
                    return (
                      <tr
                        key={row.section_id}
                        className="transition-colors hover:bg-muted/40"
                      >
                        <td className="px-3 py-4">
                          {isAssigned ? (
                            <div className="flex items-center gap-3">
                              <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-primary/10 text-primary">
                                <UserRound className="h-4 w-4" aria-hidden="true" />
                              </span>
                              <div className="min-w-0">
                                <p className="truncate font-medium text-foreground">
                                  {row.faculty_name}
                                </p>
                                <p className="truncate text-xs text-muted-foreground">
                                  {row.employee_id || row.faculty_college_id}
                                  {row.designation ? ` · ${row.designation}` : ""}
                                </p>
                              </div>
                            </div>
                          ) : (
                            <span className="text-sm text-muted-foreground">
                              Not assigned
                            </span>
                          )}
                        </td>
                        <td className="px-3 py-4">
                          <p className="text-foreground">{row.department_name}</p>
                          <p className="text-xs text-muted-foreground">
                            {row.department_code}
                          </p>
                        </td>
                        <td className="px-3 py-4 text-muted-foreground">
                          {row.academic_year_name}
                          {!row.academic_year_is_active && (
                            <span className="ml-1.5 text-xs text-amber-700">
                              (Inactive)
                            </span>
                          )}
                        </td>
                        <td className="px-3 py-4">
                          <Badge variant="outline" className="font-semibold">
                            {row.section_name}
                          </Badge>
                        </td>
                        <td className="px-3 py-4">
                          <Badge
                            className={
                              isAssigned
                                ? "bg-emerald-50 text-emerald-700 hover:bg-emerald-50"
                                : "bg-amber-50 text-amber-700 hover:bg-amber-50"
                            }
                          >
                            {isAssigned ? "Assigned" : "Unassigned"}
                          </Badge>
                        </td>
                        <td className="px-3 py-4">
                          <div className="flex justify-end gap-1">
                            {isAssigned ? (
                              <>
                                <Button
                                  type="button"
                                  variant="ghost"
                                  size="sm"
                                  aria-label={`Change faculty assignment for ${row.department_code} Section ${row.section_name}`}
                                  onClick={() =>
                                    setDialog({ kind: "change", row })
                                  }
                                >
                                  <ArrowRightLeft className="h-4 w-4" />
                                  <span>Change</span>
                                </Button>
                                <Button
                                  type="button"
                                  variant="ghost"
                                  size="sm"
                                  className="text-red-600 hover:bg-red-50 hover:text-red-700"
                                  aria-label={`Remove assignment for ${row.department_code} Section ${row.section_name}`}
                                  onClick={() =>
                                    setDialog({ kind: "remove", row })
                                  }
                                >
                                  <UserRoundMinus className="h-4 w-4" />
                                  <span>Remove</span>
                                </Button>
                              </>
                            ) : (
                              <Button
                                type="button"
                                size="sm"
                                variant="outline"
                                aria-label={`Assign faculty to ${row.department_code} Section ${row.section_name}`}
                                onClick={() =>
                                  setDialog({ kind: "assign", row })
                                }
                              >
                                <UserRoundPlus className="h-4 w-4" />
                                <span>Assign</span>
                              </Button>
                            )}
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
              <p className="pt-3 text-xs text-muted-foreground">
                Showing {visibleRows.length} of {rows.length} sections
              </p>
            </div>
          )}
        </CardContent>
      </Card>

      {(dialog?.kind === "assign" || dialog?.kind === "change") && (
        <AssignOrChangeDialog
          key={`${dialog.kind}-${dialog.row.section_id}`}
          mode={dialog.kind}
          row={dialog.row}
          isSaving={assignMutation.isPending || changeMutation.isPending}
          onClose={() => setDialog(null)}
          onSubmit={(facultyId) => {
            if (dialog.kind === "assign") {
              assignMutation.mutate({
                faculty_id: facultyId,
                academic_year_id: dialog.row.academic_year_id,
                section_id: dialog.row.section_id,
              });
            } else if (dialog.row.assignment_id) {
              changeMutation.mutate({
                assignmentId: dialog.row.assignment_id,
                facultyId,
              });
            }
          }}
        />
      )}

      {dialog?.kind === "remove" && dialog.row.assignment_id && (
        <RemoveAssignmentDialog
          row={dialog.row}
          isRemoving={removeMutation.isPending}
          onClose={() => setDialog(null)}
          onConfirm={() => {
            if (dialog.row.assignment_id) {
              removeMutation.mutate(dialog.row.assignment_id);
            }
          }}
        />
      )}
    </div>
  );
}

function AssignOrChangeDialog({
  mode,
  row,
  isSaving,
  onClose,
  onSubmit,
}: {
  mode: "assign" | "change";
  row: FacultySectionAssignmentRow;
  isSaving: boolean;
  onClose: () => void;
  onSubmit: (facultyId: string) => void;
}) {
  const [selectedFacultyId, setSelectedFacultyId] = useState("");
  useEscapeToClose(!isSaving, onClose);

  const optionsQuery = useQuery({
    queryKey: [
      "faculty-assignment-options",
      row.department_id,
      row.academic_year_id,
      row.section_id,
    ],
    queryFn: () =>
      endpoints.facultyAssignments.options(
        row.department_id,
        row.academic_year_id,
        row.section_id
      ),
  });

  const eligibleFaculty = optionsQuery.data?.unassigned_faculty ?? [];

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
        aria-labelledby="assignment-dialog-title"
        className="w-full max-w-lg rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="flex items-start justify-between border-b border-border px-6 py-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">
              {row.department_code} · {row.academic_year_name}
            </p>
            <h3
              id="assignment-dialog-title"
              className="mt-1 text-lg font-semibold"
            >
              {mode === "assign"
                ? `Assign faculty — Section ${row.section_name}`
                : `Change assignment — Section ${row.section_name}`}
            </h3>
            <p className="mt-1 text-sm text-muted-foreground">
              {mode === "change" && row.faculty_name
                ? `Currently assigned to ${row.faculty_name}. Select another eligible faculty member from ${row.department_name}.`
                : `Select an active, unassigned faculty member from ${row.department_name}.`}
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
            if (!selectedFacultyId) {
              toast.error("Select a faculty member.");
              return;
            }
            onSubmit(selectedFacultyId);
          }}
        >
          {optionsQuery.isLoading && (
            <Skeleton className="h-10 w-full rounded-md" />
          )}

          {optionsQuery.isError && (
            <ErrorState
              title="Could not load eligible faculty"
              message={
                optionsQuery.error instanceof Error
                  ? optionsQuery.error.message
                  : "Failed to load eligible faculty."
              }
              onRetry={() => void optionsQuery.refetch()}
            />
          )}

          {!optionsQuery.isLoading && !optionsQuery.isError && (
            <div className="space-y-2">
              <Label htmlFor="dialog-faculty-select">
                Eligible faculty member
              </Label>
              <select
                id="dialog-faculty-select"
                className={SELECT_CLASS}
                value={selectedFacultyId}
                onChange={(event) => setSelectedFacultyId(event.target.value)}
                disabled={isSaving || eligibleFaculty.length === 0}
              >
                <option value="">Select faculty member</option>
                {eligibleFaculty.map((faculty) => (
                  <option key={faculty.faculty_id} value={faculty.faculty_id}>
                    {faculty.full_name} ·{" "}
                    {faculty.employee_id ?? faculty.college_id}
                    {faculty.designation ? ` (${faculty.designation})` : ""}
                  </option>
                ))}
              </select>
              {eligibleFaculty.length === 0 && (
                <p className="text-xs text-amber-700">
                  No unassigned active faculty members are currently available
                  in {row.department_name} for {row.academic_year_name}.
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
                optionsQuery.isLoading ||
                optionsQuery.isError ||
                !selectedFacultyId
              }
            >
              {isSaving ? (
                <LoaderCircle className="h-4 w-4 animate-spin" />
              ) : mode === "assign" ? (
                <CheckCircle2 className="h-4 w-4" />
              ) : (
                <ArrowRightLeft className="h-4 w-4" />
              )}
              <span>
                {isSaving
                  ? "Saving..."
                  : mode === "assign"
                    ? "Assign faculty"
                    : "Save new assignment"}
              </span>
            </Button>
          </div>
        </form>
      </section>
    </div>
  );
}

function RemoveAssignmentDialog({
  row,
  isRemoving,
  onClose,
  onConfirm,
}: {
  row: FacultySectionAssignmentRow;
  isRemoving: boolean;
  onClose: () => void;
  onConfirm: () => void;
}) {
  useEscapeToClose(!isRemoving, onClose);

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4 backdrop-blur-sm"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !isRemoving) onClose();
      }}
    >
      <section
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="remove-assignment-title"
        aria-describedby="remove-assignment-description"
        className="w-full max-w-md rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="p-6">
          <div className="mb-4 flex h-11 w-11 items-center justify-center rounded-full bg-amber-50 text-amber-700">
            <AlertTriangle className="h-5 w-5" aria-hidden="true" />
          </div>
          <h3 id="remove-assignment-title" className="text-lg font-semibold">
            Remove {row.faculty_name}&apos;s assignment?
          </h3>
          <p
            id="remove-assignment-description"
            className="mt-2 text-sm leading-6 text-muted-foreground"
          >
            This unassigns {row.faculty_name} from {row.department_code} ·{" "}
            {row.academic_year_name} · Section {row.section_name}. The faculty
            account and section remain untouched.
          </p>
        </div>
        <div className="flex flex-col-reverse gap-2 border-t border-border bg-muted/30 px-6 py-4 sm:flex-row sm:justify-end">
          <Button
            type="button"
            variant="outline"
            onClick={onClose}
            disabled={isRemoving}
          >
            Cancel
          </Button>
          <Button
            type="button"
            variant="destructive"
            onClick={onConfirm}
            disabled={isRemoving}
          >
            {isRemoving ? (
              <LoaderCircle className="h-4 w-4 animate-spin" />
            ) : (
              <UserRoundMinus className="h-4 w-4" />
            )}
            <span>{isRemoving ? "Removing..." : "Remove assignment"}</span>
          </Button>
        </div>
      </section>
    </div>
  );
}
