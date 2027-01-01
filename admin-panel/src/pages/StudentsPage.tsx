import { useEffect, useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  AlertTriangle,
  ArrowRightLeft,
  CalendarDays,
  CheckCircle2,
  Download,
  FileSpreadsheet,
  LoaderCircle,
  Pencil,
  Plus,
  Power,
  RefreshCw,
  Search,
  Upload,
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
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import { endpoints } from "@/lib/endpoints";
import type {
  AcademicYear,
  AdminStudent,
  BulkImportStudentsResponse,
  ChangeStudentSectionInput,
  CreateStudentInput,
  Department,
  Section,
  StudentFilter,
  UpdateStudentInput,
} from "@/types/api";

type StudentDialog =
  | { kind: "create" }
  | { kind: "bulk-import" }
  | { kind: "edit"; student: AdminStudent }
  | { kind: "change-section"; student: AdminStudent }
  | { kind: "toggle-status"; student: AdminStudent }
  | null;

const MAX_BULK_FILE_BYTES = 5 * 1024 * 1024;
const SAMPLE_CSV_CONTENT = [
  "roll_number,full_name,department_code,academic_year,section_name,semester,password",
  "24CSE001,Aarav Rao,CSE,2026-27,A,1,SecurePass123!",
  "24CSE002,Diya Sharma,CSE,2026-27,A,1,SecurePass456!",
].join("\n");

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

function sectionOptionLabel(
  section: Section,
  yearNameById: Record<string, string>
) {
  const yearName =
    section.academic_year_name ?? yearNameById[section.academic_year_id];
  return yearName ? `${section.name} · ${yearName}` : section.name;
}

function parseSemester(raw: string): { value: number | null; error?: string } {
  const trimmed = raw.trim();
  if (!trimmed) return { value: null };
  const num = Number(trimmed);
  if (!Number.isInteger(num) || num < 1 || num > 8) {
    return { value: null, error: "Semester must be a whole number from 1 to 8." };
  }
  return { value: num };
}

export function StudentsPage() {
  const queryClient = useQueryClient();
  const [departmentId, setDepartmentId] = useState("");
  const [academicYearId, setAcademicYearId] = useState("");
  const [sectionId, setSectionId] = useState("");
  const [statusFilter, setStatusFilter] = useState<StatusFilter>("all");
  const [search, setSearch] = useState("");
  const [dialog, setDialog] = useState<StudentDialog>(null);

  const activeFilters: StudentFilter = useMemo(
    () => ({
      ...(departmentId ? { department_id: departmentId } : {}),
      ...(academicYearId ? { academic_year_id: academicYearId } : {}),
      ...(sectionId ? { section_id: sectionId } : {}),
    }),
    [departmentId, academicYearId, sectionId]
  );

  const departmentQuery = useQuery({
    queryKey: ["departments"],
    queryFn: endpoints.academic.departments,
  });
  const academicYearQuery = useQuery({
    queryKey: ["academic-years"],
    queryFn: endpoints.academic.academicYears,
  });
  const sectionQuery = useQuery({
    queryKey: ["sections"],
    queryFn: () => endpoints.academic.sections(),
  });
  const studentsQuery = useQuery({
    queryKey: ["admin-students", activeFilters],
    queryFn: () => endpoints.students.list(activeFilters),
  });

  const invalidateRelated = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ["admin-students"] }),
      queryClient.invalidateQueries({ queryKey: ["dashboard", "admin"] }),
      queryClient.invalidateQueries({ queryKey: ["departments"] }),
      queryClient.invalidateQueries({ queryKey: ["sections"] }),
    ]);
  };

  const createStudent = useMutation({
    mutationFn: endpoints.students.create,
    onSuccess: async (result) => {
      toast.success(result.message);
      setDialog(null);
      await invalidateRelated();
    },
    onError: (error) => toast.error(error.message),
  });

  const updateStudent = useMutation({
    mutationFn: ({
      studentId,
      payload,
    }: {
      studentId: string;
      payload: UpdateStudentInput;
    }) => endpoints.students.update(studentId, payload),
    onSuccess: async () => {
      toast.success("Student details updated successfully.");
      setDialog(null);
      await invalidateRelated();
    },
    onError: (error) => toast.error(error.message),
  });

  const changeSection = useMutation({
    mutationFn: ({
      studentId,
      payload,
    }: {
      studentId: string;
      payload: ChangeStudentSectionInput;
    }) => endpoints.students.changeSection(studentId, payload),
    onSuccess: async (updated) => {
      toast.success(
        `Moved ${updated.full_name} to ${updated.department_name} · Section ${updated.section_name}.`
      );
      setDialog(null);
      await invalidateRelated();
    },
    onError: (error) => toast.error(error.message),
  });

  const toggleStatus = useMutation({
    mutationFn: ({
      studentId,
      is_active,
    }: {
      studentId: string;
      is_active: boolean;
    }) => endpoints.students.setStatus(studentId, is_active),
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
  const academicYears = academicYearQuery.data ?? [];
  const sections = sectionQuery.data ?? [];

  const departmentCodeById = useMemo(
    () =>
      Object.fromEntries(departments.map((dept) => [dept.id, dept.code])),
    [departments]
  );

  const yearNameById = useMemo(
    () =>
      Object.fromEntries(academicYears.map((year) => [year.id, year.name])),
    [academicYears]
  );

  const filterSections = sections.filter(
    (section) =>
      (!departmentId || section.department_id === departmentId) &&
      (!academicYearId || section.academic_year_id === academicYearId)
  );

  const students = studentsQuery.data ?? [];
  const activeCount = students.filter((student) => student.is_active).length;
  const inactiveCount = students.length - activeCount;

  const visibleStudents = useMemo(() => {
    const normalizedSearch = search.trim().toLocaleLowerCase();
    return students.filter((student) => {
      if (statusFilter === "active" && !student.is_active) return false;
      if (statusFilter === "inactive" && student.is_active) return false;
      if (!normalizedSearch) return true;
      return [
        student.full_name,
        student.college_id,
        student.roll_number,
        student.department_name,
        departmentCodeById[student.department_id] ?? "",
        student.academic_year_name,
        student.section_name,
      ]
        .join(" ")
        .toLocaleLowerCase()
        .includes(normalizedSearch);
    });
  }, [search, statusFilter, students, departmentCodeById]);

  const selectedDepartmentName = departments.find(
    (d) => d.id === departmentId
  )?.name;
  const selectedYearName = academicYears.find(
    (y) => y.id === academicYearId
  )?.name;
  const selectedSectionName = sections.find((s) => s.id === sectionId)?.name;

  const hasFilters =
    Boolean(departmentId) ||
    Boolean(academicYearId) ||
    Boolean(sectionId) ||
    Boolean(search.trim()) ||
    statusFilter !== "all";

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Institution"
        title="Students"
        description="Manage student profiles, academic section placements, and account activation status."
        actions={
          <>
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => {
                void departmentQuery.refetch();
                void academicYearQuery.refetch();
                void sectionQuery.refetch();
                void studentsQuery.refetch();
              }}
              disabled={
                departmentQuery.isFetching ||
                academicYearQuery.isFetching ||
                sectionQuery.isFetching ||
                studentsQuery.isFetching
              }
            >
              <RefreshCw
                className={`h-3.5 w-3.5 ${
                  studentsQuery.isFetching ? "animate-spin" : ""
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
              <span>Add student</span>
            </Button>
          </>
        }
      />

      <div className="grid gap-4 sm:grid-cols-3">
        <Card>
          <CardContent className="flex items-center justify-between p-5">
            <div>
              <p className="text-sm font-medium text-muted-foreground">
                Loaded students
              </p>
              <p className="mt-1 text-3xl font-bold tracking-tight">
                {studentsQuery.isLoading || (studentsQuery.isError && !studentsQuery.data)
                  ? "—"
                  : students.length}
              </p>
            </div>
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-primary/10 text-primary">
              <UserRound className="h-5 w-5" aria-hidden="true" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="flex items-center justify-between p-5">
            <div>
              <p className="text-sm font-medium text-muted-foreground">
                Active accounts
              </p>
              <p className="mt-1 text-3xl font-bold tracking-tight">
                {studentsQuery.isLoading || (studentsQuery.isError && !studentsQuery.data)
                  ? "—"
                  : activeCount}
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
                Inactive accounts
              </p>
              <p className="mt-1 text-3xl font-bold tracking-tight">
                {studentsQuery.isLoading || (studentsQuery.isError && !studentsQuery.data)
                  ? "—"
                  : inactiveCount}
              </p>
            </div>
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-amber-50 text-amber-700">
              <AlertTriangle className="h-5 w-5" aria-hidden="true" />
            </div>
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Filter students</CardTitle>
          <CardDescription>
            Filter by department, academic year, section, or account status.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          {(departmentQuery.isError ||
            academicYearQuery.isError ||
            sectionQuery.isError) && (
            <ErrorState
              title="Academic filters could not be loaded"
              message="Check the academic endpoints and try again."
              onRetry={() => {
                void departmentQuery.refetch();
                void academicYearQuery.refetch();
                void sectionQuery.refetch();
              }}
            />
          )}
          <div className="grid gap-4 md:grid-cols-3">
            <div className="space-y-2">
              <Label htmlFor="student-department">Department</Label>
              <select
                id="student-department"
                className={SELECT_CLASS}
                value={departmentId}
                onChange={(event) => {
                  setDepartmentId(event.target.value);
                  setSectionId("");
                }}
                disabled={departmentQuery.isLoading || departmentQuery.isError}
              >
                <option value="">All departments</option>
                {departments.map((department) => (
                  <option key={department.id} value={department.id}>
                    {department.name} ({department.code})
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-2">
              <Label htmlFor="student-academic-year">Academic year</Label>
              <select
                id="student-academic-year"
                className={SELECT_CLASS}
                value={academicYearId}
                onChange={(event) => {
                  setAcademicYearId(event.target.value);
                  setSectionId("");
                }}
                disabled={academicYearQuery.isLoading || academicYearQuery.isError}
              >
                <option value="">All academic years</option>
                {academicYears.map((year: AcademicYear) => (
                  <option key={year.id} value={year.id}>
                    {year.name}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-2">
              <Label htmlFor="student-section">Section</Label>
              <select
                id="student-section"
                className={SELECT_CLASS}
                value={sectionId}
                onChange={(event) => setSectionId(event.target.value)}
                disabled={sectionQuery.isLoading || sectionQuery.isError}
              >
                <option value="">All sections</option>
                {filterSections.map((section) => (
                  <option key={section.id} value={section.id}>
                    {sectionOptionLabel(section, yearNameById)}
                  </option>
                ))}
              </select>
            </div>
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader className="gap-4 lg:flex-row lg:items-center lg:justify-between">
          <div className="space-y-1.5">
            <CardTitle>Student directory</CardTitle>
            <CardDescription>
              {selectedDepartmentName ?? "All departments"}
              {selectedYearName
                ? ` · ${selectedYearName}`
                : selectedSectionName
                  ? ""
                  : " · All academic years"}
              {selectedSectionName
                ? ` · Section ${selectedSectionName}`
                : " · All sections"}
            </CardDescription>
          </div>
          <div className="flex flex-col gap-2 sm:flex-row sm:items-center">
            <div
              role="group"
              aria-label="Filter by account status"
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
                aria-label="Search student records"
                placeholder="Search name, ID, roll..."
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
          {studentsQuery.isLoading && (
            <div
              className="space-y-3"
              role="status"
              aria-busy="true"
              aria-label="Loading students"
            >
              {Array.from({ length: 5 }).map((_, index) => (
                <Skeleton key={index} className="h-14 w-full rounded-lg" />
              ))}
            </div>
          )}

          {studentsQuery.isError && !studentsQuery.data && (
            <ErrorState
              title="Student records could not be loaded"
              message={
                studentsQuery.error instanceof Error
                  ? studentsQuery.error.message
                  : "The student endpoint could not be reached."
              }
              onRetry={() => void studentsQuery.refetch()}
            />
          )}

          {!studentsQuery.isLoading &&
            studentsQuery.data &&
            visibleStudents.length === 0 && (
              <div className="space-y-3">
                <EmptyState
                  title={
                    students.length === 0
                      ? "No students found"
                      : "No matching students"
                  }
                  description={
                    students.length === 0
                      ? "No student records match the selected filters."
                      : "Try another search term or clear your filters."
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
                        setSectionId("");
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

          {!studentsQuery.isLoading && visibleStudents.length > 0 && (
            <div className="overflow-x-auto">
              <table className="w-full min-w-[980px] text-left text-sm">
                <thead>
                  <tr className="border-b border-border text-xs uppercase tracking-wide text-muted-foreground">
                    <th scope="col" className="px-3 py-3 font-semibold">
                      College ID
                    </th>
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Student name
                    </th>
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Department code
                    </th>
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Academic year
                    </th>
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Section
                    </th>
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Semester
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
                  {visibleStudents.map((student) => (
                    <tr
                      key={student.student_id}
                      className="transition-colors hover:bg-muted/40"
                    >
                      <td className="px-3 py-4">
                        <p className="font-mono text-sm font-semibold text-foreground">
                          {student.college_id}
                        </p>
                      </td>
                      <td className="px-3 py-4">
                        <div className="flex items-center gap-3">
                          <span
                            className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-full ${
                              student.is_active
                                ? "bg-primary/10 text-primary"
                                : "bg-muted text-muted-foreground"
                            }`}
                          >
                            <UserRound className="h-4 w-4" aria-hidden="true" />
                          </span>
                          <p className="font-medium text-foreground">
                            {student.full_name}
                          </p>
                        </div>
                      </td>
                      <td
                        className="px-3 py-4 font-mono text-sm font-semibold text-foreground"
                        title={student.department_name}
                      >
                        {departmentCodeById[student.department_id] ??
                          student.department_name}
                      </td>
                      <td className="px-3 py-4 text-muted-foreground">
                        <span className="inline-flex items-center gap-1.5">
                          <CalendarDays className="h-3.5 w-3.5" aria-hidden="true" />
                          {student.academic_year_name}
                        </span>
                      </td>
                      <td className="px-3 py-4">
                        <Badge variant="outline">{student.section_name}</Badge>
                      </td>
                      <td className="px-3 py-4 text-muted-foreground">
                        {student.semester ? `Sem ${student.semester}` : "—"}
                      </td>
                      <td className="px-3 py-4">
                        <Badge
                          className={
                            student.is_active
                              ? "bg-emerald-50 text-emerald-700 hover:bg-emerald-50"
                              : "bg-red-50 text-red-700 hover:bg-red-50"
                          }
                        >
                          {student.is_active ? "Active" : "Inactive"}
                        </Badge>
                      </td>
                      <td className="px-3 py-4">
                        <div className="flex justify-end gap-1">
                          <Button
                            type="button"
                            variant="ghost"
                            size="sm"
                            aria-label={`Change section for ${student.full_name}`}
                            title="Change academic section"
                            onClick={() =>
                              setDialog({ kind: "change-section", student })
                            }
                          >
                            <ArrowRightLeft className="h-4 w-4" />
                            <span className="hidden xl:inline">Section</span>
                          </Button>
                          <Button
                            type="button"
                            variant="ghost"
                            size="icon"
                            aria-label={`Edit ${student.full_name}`}
                            title={`Edit ${student.full_name}`}
                            onClick={() =>
                              setDialog({ kind: "edit", student })
                            }
                          >
                            <Pencil className="h-4 w-4" />
                          </Button>
                          <Button
                            type="button"
                            variant="ghost"
                            size="icon"
                            className={
                              student.is_active
                                ? "text-amber-600 hover:bg-amber-50 hover:text-amber-700"
                                : "text-emerald-600 hover:bg-emerald-50 hover:text-emerald-700"
                            }
                            aria-label={
                              student.is_active
                                ? `Deactivate ${student.full_name}`
                                : `Activate ${student.full_name}`
                            }
                            title={
                              student.is_active
                                ? "Deactivate account"
                                : "Activate account"
                            }
                            onClick={() =>
                              setDialog({ kind: "toggle-status", student })
                            }
                          >
                            <Power className="h-4 w-4" />
                          </Button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
              <p className="pt-3 text-xs text-muted-foreground">
                Showing {visibleStudents.length} of {students.length} student
                records
              </p>
            </div>
          )}
        </CardContent>
      </Card>

      {dialog?.kind === "create" && (
        <CreateStudentDialog
          key="create-student"
          departments={departments}
          academicYears={academicYears}
          sections={sections}
          yearNameById={yearNameById}
          isSaving={createStudent.isPending}
          onClose={() => setDialog(null)}
          onSubmit={(payload) => createStudent.mutate(payload)}
        />
      )}
      {dialog?.kind === "bulk-import" && (
        <BulkUploadStudentsDialog
          key="bulk-import-students"
          onClose={() => setDialog(null)}
          onImported={() => void invalidateRelated()}
        />
      )}
      {dialog?.kind === "edit" && (
        <StudentEditorDialog
          key={dialog.student.student_id}
          student={dialog.student}
          departments={departments}
          academicYears={academicYears}
          sections={sections}
          yearNameById={yearNameById}
          isSaving={updateStudent.isPending}
          onClose={() => setDialog(null)}
          onSubmit={(payload) =>
            updateStudent.mutate({
              studentId: dialog.student.student_id,
              payload,
            })
          }
        />
      )}
      {dialog?.kind === "change-section" && (
        <ChangeSectionDialog
          key={`section-${dialog.student.student_id}`}
          student={dialog.student}
          departments={departments}
          academicYears={academicYears}
          sections={sections}
          yearNameById={yearNameById}
          isSaving={changeSection.isPending}
          onClose={() => setDialog(null)}
          onSubmit={(payload) =>
            changeSection.mutate({
              studentId: dialog.student.student_id,
              payload,
            })
          }
        />
      )}
      {dialog?.kind === "toggle-status" && (
        <ToggleStudentStatusDialog
          student={dialog.student}
          isSaving={toggleStatus.isPending}
          onClose={() => setDialog(null)}
          onConfirm={() =>
            toggleStatus.mutate({
              studentId: dialog.student.student_id,
              is_active: !dialog.student.is_active,
            })
          }
        />
      )}
    </div>
  );
}

function CreateStudentDialog({
  departments,
  academicYears,
  sections,
  yearNameById,
  isSaving,
  onClose,
  onSubmit,
}: {
  departments: Department[];
  academicYears: AcademicYear[];
  sections: Section[];
  yearNameById: Record<string, string>;
  isSaving: boolean;
  onClose: () => void;
  onSubmit: (payload: CreateStudentInput) => void;
}) {
  const [fullName, setFullName] = useState("");
  const [rollNumber, setRollNumber] = useState("");
  const [password, setPassword] = useState("");
  const [departmentId, setDepartmentId] = useState("");
  const [academicYearId, setAcademicYearId] = useState("");
  const [sectionId, setSectionId] = useState("");
  const [semester, setSemester] = useState("");
  const [errors, setErrors] = useState<Record<string, string>>({});

  useEscapeToClose(!isSaving, onClose);

  const availableSections = sections.filter(
    (section) =>
      section.department_id === departmentId &&
      (!academicYearId || section.academic_year_id === academicYearId)
  );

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
    const normalizedRollNumber = rollNumber.trim();
    const nextErrors: Record<string, string> = {};

    if (normalizedRollNumber.length < 2 || normalizedRollNumber.length > 50) {
      nextErrors.rollNumber = "Roll number must be 2–50 characters.";
    } else if (!COLLEGE_ID_PATTERN.test(normalizedRollNumber)) {
      nextErrors.rollNumber =
        "Use only letters, numbers, dots, underscores, or hyphens.";
    }
    if (normalizedName.length < 2 || normalizedName.length > 150) {
      nextErrors.fullName = "Full name must be 2–150 characters.";
    }
    if (!departmentId) {
      nextErrors.departmentId = "Select a department.";
    }
    if (!sectionId) {
      nextErrors.sectionId = "Select a section.";
    }
    const parsedSemester = parseSemester(semester);
    if (parsedSemester.error) {
      nextErrors.semester = parsedSemester.error;
    }
    if (password.length < 8) {
      nextErrors.password = "Password must be at least 8 characters.";
    }

    setErrors(nextErrors);
    if (Object.keys(nextErrors).length > 0) return;

    onSubmit({
      full_name: normalizedName,
      password,
      roll_number: normalizedRollNumber,
      section_id: sectionId,
      semester: parsedSemester.value,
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
        aria-labelledby="create-student-title"
        className="my-auto w-full max-w-2xl rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="flex items-start justify-between border-b border-border px-6 py-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">
              Institution
            </p>
            <h3 id="create-student-title" className="mt-1 text-lg font-semibold">
              Add student
            </h3>
            <p className="mt-1 text-sm text-muted-foreground">
              Create a student account and assign its academic placement.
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
        <form noValidate className="space-y-5 px-6 py-5" onSubmit={handleSubmit}>
          <div className="space-y-2">
            <Label htmlFor="new-student-roll-number">Roll number</Label>
            <Input
              id="new-student-roll-number"
              autoFocus
              maxLength={50}
              autoComplete="off"
              aria-invalid={Boolean(errors.rollNumber)}
              value={rollNumber}
              onChange={(event) => {
                setRollNumber(event.target.value);
                clearError("rollNumber");
              }}
              disabled={isSaving}
            />
            {errors.rollNumber ? (
              <p role="alert" className="text-xs font-medium text-red-600">
                {errors.rollNumber}
              </p>
            ) : (
              <p className="text-xs text-muted-foreground">
                Used as the student&apos;s sign-in ID.
              </p>
            )}
          </div>

          <div className="space-y-2">
            <Label htmlFor="new-student-name">Full name</Label>
            <Input
              id="new-student-name"
              maxLength={150}
              autoComplete="name"
              aria-invalid={Boolean(errors.fullName)}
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

          <div className="grid gap-4 sm:grid-cols-3">
            <div className="space-y-2">
              <Label htmlFor="new-student-department">Department</Label>
              <select
                id="new-student-department"
                className={SELECT_CLASS}
                value={departmentId}
                onChange={(event) => {
                  setDepartmentId(event.target.value);
                  setSectionId("");
                  clearError("departmentId");
                }}
                disabled={isSaving}
              >
                <option value="">Select department</option>
                {departments.map((department) => (
                  <option key={department.id} value={department.id}>
                    {department.name} ({department.code})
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
              <Label htmlFor="new-student-year">Academic year</Label>
              <select
                id="new-student-year"
                className={SELECT_CLASS}
                value={academicYearId}
                onChange={(event) => {
                  setAcademicYearId(event.target.value);
                  setSectionId("");
                }}
                disabled={!departmentId || isSaving}
              >
                <option value="">All years</option>
                {academicYears.map((year) => (
                  <option key={year.id} value={year.id}>
                    {year.name}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-2">
              <Label htmlFor="new-student-section">Section</Label>
              <select
                id="new-student-section"
                className={SELECT_CLASS}
                value={sectionId}
                onChange={(event) => {
                  setSectionId(event.target.value);
                  clearError("sectionId");
                }}
                disabled={!departmentId || isSaving}
              >
                <option value="">Select section</option>
                {availableSections.map((section) => (
                  <option key={section.id} value={section.id}>
                    {sectionOptionLabel(section, yearNameById)}
                  </option>
                ))}
              </select>
              {errors.sectionId && (
                <p role="alert" className="text-xs font-medium text-red-600">
                  {errors.sectionId}
                </p>
              )}
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <Label htmlFor="new-student-semester">
                Semester <span className="text-muted-foreground">(optional)</span>
              </Label>
              <Input
                id="new-student-semester"
                type="number"
                min={1}
                max={8}
                step={1}
                placeholder="1–8"
                aria-invalid={Boolean(errors.semester)}
                value={semester}
                onChange={(event) => {
                  setSemester(event.target.value);
                  clearError("semester");
                }}
                disabled={isSaving}
              />
              {errors.semester && (
                <p role="alert" className="text-xs font-medium text-red-600">
                  {errors.semester}
                </p>
              )}
            </div>
            <div className="space-y-2">
              <Label htmlFor="new-student-password">Password</Label>
              <Input
                id="new-student-password"
                type="password"
                autoComplete="new-password"
                minLength={8}
                aria-invalid={Boolean(errors.password)}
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
              <span>{isSaving ? "Creating..." : "Create student"}</span>
            </Button>
          </div>
        </form>
      </section>
    </div>
  );
}

function StudentEditorDialog({
  student,
  departments,
  academicYears,
  sections,
  yearNameById,
  isSaving,
  onClose,
  onSubmit,
}: {
  student: AdminStudent;
  departments: Department[];
  academicYears: AcademicYear[];
  sections: Section[];
  yearNameById: Record<string, string>;
  isSaving: boolean;
  onClose: () => void;
  onSubmit: (payload: UpdateStudentInput) => void;
}) {
  const [fullName, setFullName] = useState(student.full_name);
  const [rollNumber, setRollNumber] = useState(student.roll_number);
  const [departmentId, setDepartmentId] = useState(student.department_id);
  const [academicYearId, setAcademicYearId] = useState(student.academic_year_id);
  const [sectionId, setSectionId] = useState(student.section_id);
  const [semester, setSemester] = useState(
    student.semester === null ? "" : String(student.semester)
  );
  const [isActive, setIsActive] = useState(student.is_active);
  const [errors, setErrors] = useState<Record<string, string>>({});

  useEscapeToClose(!isSaving, onClose);

  const availableSections = sections.filter(
    (section) =>
      section.department_id === departmentId &&
      (!academicYearId || section.academic_year_id === academicYearId)
  );
  const sectionChanged = sectionId !== "" && sectionId !== student.section_id;

  const handleSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    const normalizedName = fullName.trim();
    const normalizedRollNumber = rollNumber.trim();
    const nextErrors: Record<string, string> = {};

    if (normalizedName.length < 2 || normalizedName.length > 150) {
      nextErrors.fullName = "Full name must be 2–150 characters.";
    }
    if (normalizedRollNumber.length < 2 || normalizedRollNumber.length > 50) {
      nextErrors.rollNumber = "Roll number must be 2–50 characters.";
    }
    if (!sectionId) {
      nextErrors.sectionId = "Select a section.";
    }
    const parsedSemester = parseSemester(semester);
    if (parsedSemester.error) {
      nextErrors.semester = parsedSemester.error;
    }

    setErrors(nextErrors);
    if (Object.keys(nextErrors).length > 0) return;

    onSubmit({
      full_name: normalizedName,
      roll_number: normalizedRollNumber,
      section_id: sectionId,
      semester: parsedSemester.value,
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
        aria-labelledby="student-edit-title"
        className="my-auto w-full max-w-xl rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="flex items-start justify-between border-b border-border px-6 py-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">
              Student record · {student.college_id}
            </p>
            <h3 id="student-edit-title" className="mt-1 text-lg font-semibold">
              Edit student details
            </h3>
            <p className="mt-1 text-sm text-muted-foreground">
              Update profile information, section placement, or status.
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
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <Label htmlFor="student-full-name">Full name</Label>
              <Input
                id="student-full-name"
                autoFocus
                maxLength={150}
                value={fullName}
                onChange={(event) => setFullName(event.target.value)}
                disabled={isSaving}
              />
              {errors.fullName && (
                <p role="alert" className="text-xs font-medium text-red-600">
                  {errors.fullName}
                </p>
              )}
            </div>
            <div className="space-y-2">
              <Label htmlFor="student-roll-number">Roll number</Label>
              <Input
                id="student-roll-number"
                maxLength={50}
                value={rollNumber}
                onChange={(event) => setRollNumber(event.target.value)}
                disabled={isSaving}
              />
              {errors.rollNumber && (
                <p role="alert" className="text-xs font-medium text-red-600">
                  {errors.rollNumber}
                </p>
              )}
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-3">
            <div className="space-y-2">
              <Label htmlFor="student-department-edit">Department</Label>
              <select
                id="student-department-edit"
                className={SELECT_CLASS}
                value={departmentId}
                onChange={(event) => {
                  setDepartmentId(event.target.value);
                  setSectionId("");
                }}
                disabled={isSaving}
              >
                {departments.map((department) => (
                  <option key={department.id} value={department.id}>
                    {department.name}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-2">
              <Label htmlFor="student-year-edit">Academic year</Label>
              <select
                id="student-year-edit"
                className={SELECT_CLASS}
                value={academicYearId}
                onChange={(event) => {
                  setAcademicYearId(event.target.value);
                  setSectionId("");
                }}
                disabled={isSaving}
              >
                <option value="">All years</option>
                {academicYears.map((year) => (
                  <option key={year.id} value={year.id}>
                    {year.name}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-2">
              <Label htmlFor="student-section-edit">Section</Label>
              <select
                id="student-section-edit"
                className={SELECT_CLASS}
                value={sectionId}
                onChange={(event) => setSectionId(event.target.value)}
                disabled={isSaving}
              >
                <option value="">Select section</option>
                {availableSections.map((section) => (
                  <option key={section.id} value={section.id}>
                    {sectionOptionLabel(section, yearNameById)}
                  </option>
                ))}
              </select>
              {errors.sectionId && (
                <p role="alert" className="text-xs font-medium text-red-600">
                  {errors.sectionId}
                </p>
              )}
            </div>
          </div>

          {sectionChanged && (
            <p className="rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-xs text-amber-800">
              Changing this student&apos;s section will automatically revoke any
              Class Representative (CR) assignment held in the previous section.
            </p>
          )}

          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <Label htmlFor="student-semester">
                Semester <span className="text-muted-foreground">(optional)</span>
              </Label>
              <Input
                id="student-semester"
                type="number"
                min={1}
                max={8}
                step={1}
                placeholder="1–8"
                value={semester}
                onChange={(event) => setSemester(event.target.value)}
                disabled={isSaving}
              />
              {errors.semester && (
                <p role="alert" className="text-xs font-medium text-red-600">
                  {errors.semester}
                </p>
              )}
            </div>
            <div className="space-y-2">
              <Label htmlFor="student-status">Account status</Label>
              <select
                id="student-status"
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

function ChangeSectionDialog({
  student,
  departments,
  academicYears,
  sections,
  yearNameById,
  isSaving,
  onClose,
  onSubmit,
}: {
  student: AdminStudent;
  departments: Department[];
  academicYears: AcademicYear[];
  sections: Section[];
  yearNameById: Record<string, string>;
  isSaving: boolean;
  onClose: () => void;
  onSubmit: (payload: ChangeStudentSectionInput) => void;
}) {
  const [departmentId, setDepartmentId] = useState(student.department_id);
  const [academicYearId, setAcademicYearId] = useState(student.academic_year_id);
  const [sectionId, setSectionId] = useState(student.section_id);
  const [semester, setSemester] = useState(
    student.semester === null ? "" : String(student.semester)
  );
  const [error, setError] = useState<string | null>(null);

  useEscapeToClose(!isSaving, onClose);

  const availableSections = sections.filter(
    (section) =>
      section.department_id === departmentId &&
      (!academicYearId || section.academic_year_id === academicYearId)
  );
  const unchanged =
    sectionId === student.section_id &&
    (semester.trim() ? Number(semester) : null) === student.semester;

  const handleSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    if (!sectionId) {
      setError("Select a target section.");
      return;
    }
    const parsedSemester = parseSemester(semester);
    if (parsedSemester.error) {
      setError(parsedSemester.error);
      return;
    }
    setError(null);
    onSubmit({ section_id: sectionId, semester: parsedSemester.value });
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
        aria-labelledby="change-section-title"
        className="my-auto w-full max-w-lg rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="flex items-start justify-between border-b border-border px-6 py-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">
              {student.college_id} · {student.roll_number}
            </p>
            <h3 id="change-section-title" className="mt-1 text-lg font-semibold">
              Change academic section
            </h3>
            <p className="mt-1 text-sm text-muted-foreground">
              Currently in {student.department_name} ·{" "}
              {student.academic_year_name} · Section {student.section_name}.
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
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <Label htmlFor="transfer-dept">Department</Label>
              <select
                id="transfer-dept"
                className={SELECT_CLASS}
                value={departmentId}
                onChange={(event) => {
                  setDepartmentId(event.target.value);
                  setSectionId("");
                }}
                disabled={isSaving}
              >
                {departments.map((department) => (
                  <option key={department.id} value={department.id}>
                    {department.name} ({department.code})
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-2">
              <Label htmlFor="transfer-year">Academic year</Label>
              <select
                id="transfer-year"
                className={SELECT_CLASS}
                value={academicYearId}
                onChange={(event) => {
                  setAcademicYearId(event.target.value);
                  setSectionId("");
                }}
                disabled={isSaving}
              >
                <option value="">All years</option>
                {academicYears.map((year) => (
                  <option key={year.id} value={year.id}>
                    {year.name}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <Label htmlFor="transfer-section">New section</Label>
              <select
                id="transfer-section"
                className={SELECT_CLASS}
                value={sectionId}
                onChange={(event) => setSectionId(event.target.value)}
                disabled={isSaving}
              >
                <option value="">Select section</option>
                {availableSections.map((section) => (
                  <option key={section.id} value={section.id}>
                    {sectionOptionLabel(section, yearNameById)}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-2">
              <Label htmlFor="transfer-semester">
                Semester <span className="text-muted-foreground">(optional)</span>
              </Label>
              <Input
                id="transfer-semester"
                type="number"
                min={1}
                max={8}
                step={1}
                placeholder="1–8"
                value={semester}
                onChange={(event) => setSemester(event.target.value)}
                disabled={isSaving}
              />
            </div>
          </div>

          {sectionId && sectionId !== student.section_id && (
            <p className="rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-xs text-amber-800">
              Any Class Representative (CR) assignment in Section{" "}
              {student.section_name} will be revoked upon transfer.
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
            <Button type="submit" disabled={isSaving || unchanged}>
              {isSaving ? (
                <LoaderCircle className="h-4 w-4 animate-spin" />
              ) : (
                <ArrowRightLeft className="h-4 w-4" />
              )}
              <span>{isSaving ? "Updating..." : "Update section"}</span>
            </Button>
          </div>
        </form>
      </section>
    </div>
  );
}

function ToggleStudentStatusDialog({
  student,
  isSaving,
  onClose,
  onConfirm,
}: {
  student: AdminStudent;
  isSaving: boolean;
  onClose: () => void;
  onConfirm: () => void;
}) {
  const isCurrentlyActive = student.is_active;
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
        aria-labelledby="toggle-student-title"
        aria-describedby="toggle-student-description"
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
          <h3 id="toggle-student-title" className="text-lg font-semibold">
            {isCurrentlyActive ? "Deactivate" : "Activate"} {student.full_name}?
          </h3>
          <p
            id="toggle-student-description"
            className="mt-2 text-sm leading-6 text-muted-foreground"
          >
            {isCurrentlyActive
              ? "Deactivating disables sign-in, removes any CR assignment, and clears registered push tokens while preserving permission history. You can reactivate this account anytime."
              : "Reactivating restores sign-in access for this student account."}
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

function readFileAsBase64(file: File): Promise<string> {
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

function downloadSampleCsvTemplate() {
  const blob = new Blob([SAMPLE_CSV_CONTENT], {
    type: "text/csv;charset=utf-8;",
  });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = "edupass-students-template.csv";
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}

function BulkUploadStudentsDialog({
  onClose,
  onImported,
}: {
  onClose: () => void;
  onImported: () => void;
}) {
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [fileError, setFileError] = useState<string | null>(null);
  const [summary, setSummary] = useState<BulkImportStudentsResponse | null>(
    null
  );

  const importMutation = useMutation({
    mutationFn: endpoints.students.bulkImport,
    onSuccess: (result) => {
      setSummary(result);
      if (result.created > 0) {
        onImported();
        toast.success(
          `Imported ${result.created} of ${result.total} student${result.total === 1 ? "" : "s"}.`
        );
      } else {
        toast.error("No students were imported. Review the row errors below.");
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
      const base64 = await readFileAsBase64(selectedFile);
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
        aria-labelledby="bulk-import-title"
        className="my-auto w-full max-w-3xl rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="flex items-start justify-between border-b border-border px-6 py-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">
              Institution · Students
            </p>
            <h3 id="bulk-import-title" className="mt-1 text-lg font-semibold">
              Bulk upload students
            </h3>
            <p className="mt-1 text-sm text-muted-foreground">
              Upload an Excel (.xlsx) or CSV (.csv) sheet to create multiple
              student accounts at once (up to 500 rows, max 5 MB).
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
                onClick={downloadSampleCsvTemplate}
              >
                <Download className="h-4 w-4" />
                <span>Download sample CSV</span>
              </Button>
            </div>
            <div className="overflow-x-auto rounded-lg border border-border bg-card">
              <table className="w-full min-w-[620px] text-left text-xs">
                <thead className="bg-muted/60 text-muted-foreground">
                  <tr>
                    <th scope="col" className="px-2.5 py-2 font-mono font-semibold">
                      roll_number*
                    </th>
                    <th scope="col" className="px-2.5 py-2 font-mono font-semibold">
                      full_name*
                    </th>
                    <th scope="col" className="px-2.5 py-2 font-mono font-semibold">
                      department_code*
                    </th>
                    <th scope="col" className="px-2.5 py-2 font-mono font-semibold">
                      academic_year*
                    </th>
                    <th scope="col" className="px-2.5 py-2 font-mono font-semibold">
                      section_name*
                    </th>
                    <th scope="col" className="px-2.5 py-2 font-mono font-semibold">
                      semester
                    </th>
                    <th scope="col" className="px-2.5 py-2 font-mono font-semibold">
                      password*
                    </th>
                  </tr>
                </thead>
                <tbody>
                  <tr className="border-t border-border text-muted-foreground">
                    <td className="px-2.5 py-2 font-mono">24CSE001</td>
                    <td className="px-2.5 py-2">Aarav Rao</td>
                    <td className="px-2.5 py-2 font-mono">CSE</td>
                    <td className="px-2.5 py-2">2026-27</td>
                    <td className="px-2.5 py-2">A</td>
                    <td className="px-2.5 py-2">1</td>
                    <td className="px-2.5 py-2 font-mono">SecurePass123!</td>
                  </tr>
                </tbody>
              </table>
            </div>
            <p className="text-xs text-muted-foreground">
              Required columns are marked with *. Roll number is used as the
              student&apos;s login ID, semester is optional (1–8), and password
              must be at least 8 characters.
            </p>
          </div>

          <div className="space-y-2">
            <Label htmlFor="bulk-student-file">Select CSV or Excel file</Label>
            <Input
              id="bulk-student-file"
              type="file"
              accept=".csv,.xlsx,text/csv,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
              onChange={handleFileChange}
              disabled={importMutation.isPending}
              className="cursor-pointer file:mr-3 file:rounded-md file:border-0 file:bg-primary/10 file:px-3 file:py-1 file:text-xs file:font-medium file:text-primary"
            />
            {selectedFile && !fileError && (
              <p className="text-xs text-muted-foreground">
                Selected: <span className="font-medium text-foreground">{selectedFile.name}</span>{" "}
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
                      <th scope="col" className="px-3 py-2 font-semibold">Roll no.</th>
                      <th scope="col" className="px-3 py-2 font-semibold">Name</th>
                      <th scope="col" className="px-3 py-2 font-semibold">Status</th>
                      <th scope="col" className="px-3 py-2 font-semibold">Message</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-border">
                    {summary.results.map((item) => (
                      <tr key={`${item.row_number}-${item.roll_number}`}>
                        <td className="px-3 py-2 font-mono">{item.row_number}</td>
                        <td className="px-3 py-2 font-mono">{item.roll_number || "—"}</td>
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
                  : "Upload & import students"}
              </span>
            </Button>
          </div>
        </form>
      </section>
    </div>
  );
}
