import { useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  AlertTriangle,
  CalendarDays,
  LoaderCircle,
  Pencil,
  Plus,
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
import type {
  AcademicYear,
  AdminStudent,
  CreateStudentInput,
  Department,
  Section,
  StudentFilter,
  UpdateStudentInput,
} from "@/types/api";

type StudentDialog =
  | { kind: "create" }
  | { kind: "edit"; student: AdminStudent }
  | { kind: "deactivate"; student: AdminStudent }
  | null;

function SelectClassName() {
  return "h-10 w-full rounded-lg border border-input bg-card px-3 text-sm text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring disabled:cursor-not-allowed disabled:opacity-50";
}

export function StudentsPage() {
  const queryClient = useQueryClient();
  const [departmentId, setDepartmentId] = useState("");
  const [academicYearId, setAcademicYearId] = useState("");
  const [sectionId, setSectionId] = useState("");
  const [appliedFilters, setAppliedFilters] = useState<StudentFilter | null>(
    null
  );
  const [requestVersion, setRequestVersion] = useState(0);
  const [search, setSearch] = useState("");
  const [showInactive, setShowInactive] = useState(false);
  const [dialog, setDialog] = useState<StudentDialog>(null);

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
    queryFn: endpoints.academic.sections,
  });
  const studentsQuery = useQuery({
    queryKey: ["admin-students", appliedFilters, requestVersion],
    queryFn: () => {
      if (!appliedFilters) {
        throw new Error("Choose a department before loading students.");
      }
      return endpoints.students.list(appliedFilters);
    },
    enabled: appliedFilters !== null,
  });

  const createStudent = useMutation({
    mutationFn: endpoints.students.create,
    onSuccess: async (result) => {
      toast.success(result.message);
      setDialog(null);
      await queryClient.invalidateQueries({ queryKey: ["admin-students"] });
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
      await queryClient.invalidateQueries({ queryKey: ["admin-students"] });
    },
    onError: (error) => toast.error(error.message),
  });

  const deactivateStudent = useMutation({
    mutationFn: endpoints.students.delete,
    onSuccess: async (result) => {
      toast.success(result.message);
      setDialog(null);
      await queryClient.invalidateQueries({ queryKey: ["admin-students"] });
    },
    onError: (error) => toast.error(error.message),
  });

  const departments = departmentQuery.data ?? [];
  const academicYears = academicYearQuery.data ?? [];
  const sections = sectionQuery.data ?? [];
  const availableSections = sections.filter(
    (section) =>
      section.department_id === departmentId &&
      (!academicYearId || section.academic_year_id === academicYearId)
  );
  const loadedAcademicYearName = academicYears.find(
    (year) => year.id === appliedFilters?.academic_year_id
  )?.name;
  const loadedDepartmentName = departments.find(
    (department) => department.id === appliedFilters?.department_id
  )?.name;
  const loadedSectionName = sections.find(
    (section) => section.id === appliedFilters?.section_id
  )?.name;
  const students = studentsQuery.data ?? [];
  const visibleStudents = useMemo(() => {
    const normalizedSearch = search.trim().toLocaleLowerCase();
    return students.filter((student) => {
      if (!showInactive && !student.is_active) return false;
      if (!normalizedSearch) return true;
      return [
        student.full_name,
        student.college_id,
        student.roll_number,
        student.department_name,
        student.section_name,
      ]
        .join(" ")
        .toLocaleLowerCase()
        .includes(normalizedSearch);
    });
  }, [search, showInactive, students]);

  const retrieveStudents = () => {
    if (!departmentId) {
      toast.error("Select a department to retrieve students.");
      return;
    }

    const filters: StudentFilter = {
      department_id: departmentId,
      ...(academicYearId ? { academic_year_id: academicYearId } : {}),
      ...(sectionId ? { section_id: sectionId } : {}),
    };
    setAppliedFilters(filters);
    setRequestVersion((version) => version + 1);
  };

  const submitStudentUpdate = (
    studentId: string,
    payload: UpdateStudentInput
  ) => {
    updateStudent.mutate({ studentId, payload });
  };

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Institution"
        title="Students"
        description="Find student records by department and section, then update or deactivate them."
        actions={
          <>
            <Button
              variant="outline"
              size="sm"
              onClick={() => {
                void departmentQuery.refetch();
                void academicYearQuery.refetch();
                void sectionQuery.refetch();
                if (appliedFilters) {
                  setRequestVersion((version) => version + 1);
                }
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
                  departmentQuery.isFetching ||
                  academicYearQuery.isFetching ||
                  sectionQuery.isFetching ||
                  studentsQuery.isFetching
                    ? "animate-spin"
                    : ""
                }`}
              />
              <span>Refresh</span>
            </Button>
            <Button size="sm" onClick={() => setDialog({ kind: "create" })}>
              <Plus className="h-4 w-4" />
              <span>Add student</span>
            </Button>
          </>
        }
      />

      <Card>
        <CardHeader>
          <CardTitle>Choose student group</CardTitle>
          <CardDescription>
            Select a department, optionally narrow it by academic year, and
            retrieve students for all or one section.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          {(departmentQuery.isError ||
            academicYearQuery.isError ||
            sectionQuery.isError) && (
            <ErrorState
              title="Academic selections could not be loaded"
              message="Check the academic endpoints and try again."
              onRetry={() => {
                void departmentQuery.refetch();
                void academicYearQuery.refetch();
                void sectionQuery.refetch();
              }}
            />
          )}
          <div className="grid gap-4 md:grid-cols-[1fr_1fr_1fr_auto] md:items-end">
            <div className="space-y-2">
              <label
                htmlFor="student-department"
                className="text-sm font-medium"
              >
                Department
              </label>
              <select
                id="student-department"
                className={SelectClassName()}
                value={departmentId}
                onChange={(event) => {
                  setDepartmentId(event.target.value);
                  setAcademicYearId("");
                  setSectionId("");
                }}
                disabled={departmentQuery.isLoading || departmentQuery.isError}
              >
                <option value="">Select a department</option>
                {departments.map((department) => (
                  <option key={department.id} value={department.id}>
                    {department.name} ({department.code})
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-2">
              <label
                htmlFor="student-academic-year"
                className="text-sm font-medium"
              >
                Academic year
              </label>
              <select
                id="student-academic-year"
                className={SelectClassName()}
                value={academicYearId}
                onChange={(event) => {
                  setAcademicYearId(event.target.value);
                  setSectionId("");
                }}
                disabled={
                  !departmentId ||
                  academicYearQuery.isLoading || academicYearQuery.isError
                }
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
              <label htmlFor="student-section" className="text-sm font-medium">
                Section
              </label>
              <select
                id="student-section"
                className={SelectClassName()}
                value={sectionId}
                onChange={(event) => setSectionId(event.target.value)}
                disabled={
                  !departmentId ||
                  sectionQuery.isLoading ||
                  sectionQuery.isError
                }
              >
                <option value="">
                  {departmentId
                    ? "All sections"
                    : "Select a department first"}
                </option>
                {availableSections.map((section) => (
                  <option key={section.id} value={section.id}>
                    {section.name}
                    {section.academic_year_name
                      ? ` · ${section.academic_year_name}`
                      : ""}
                  </option>
                ))}
              </select>
            </div>
            <Button
              onClick={retrieveStudents}
              disabled={!departmentId || studentsQuery.isFetching}
              className="w-full md:w-auto"
            >
              {studentsQuery.isFetching ? (
                <LoaderCircle className="h-4 w-4 animate-spin" />
              ) : (
                <Search className="h-4 w-4" />
              )}
              <span>Retrieve students</span>
            </Button>
          </div>
          {departmentId &&
            availableSections.length === 0 &&
            !sectionQuery.isLoading && (
            <p className="text-xs text-muted-foreground">
              No sections are configured for this department. You can still
              retrieve the department to confirm it has no student records.
            </p>
          )}
        </CardContent>
      </Card>

      {!appliedFilters && (
        <EmptyState
          title="Select a department to get started"
          description="Choose a department and optionally a section, then retrieve the matching student records."
        />
      )}

      {appliedFilters && studentsQuery.isLoading && (
        <Card>
          <CardContent className="space-y-3 p-5">
            <div className="h-4 w-48 animate-pulse rounded bg-muted" />
            <div className="h-12 animate-pulse rounded-lg bg-muted" />
            <div className="h-12 animate-pulse rounded-lg bg-muted" />
            <div className="h-12 animate-pulse rounded-lg bg-muted" />
          </CardContent>
        </Card>
      )}

      {studentsQuery.isError && (
        <ErrorState
          title="Student records could not be loaded"
          message={
            studentsQuery.error instanceof Error
              ? studentsQuery.error.message
              : "The student endpoint could not be reached."
          }
          onRetry={() => {
            setRequestVersion((version) => version + 1);
          }}
        />
      )}

      {appliedFilters && studentsQuery.data && !studentsQuery.isError && (
        <Card>
          <CardHeader className="gap-4 lg:flex-row lg:items-center lg:justify-between">
            <div className="space-y-1.5">
              <CardTitle>Student directory</CardTitle>
              <CardDescription>
                {loadedDepartmentName ?? "Selected department"}
                {loadedAcademicYearName
                  ? ` · ${loadedAcademicYearName}`
                  : " · All academic years"}
                {loadedSectionName ? ` · Section ${loadedSectionName}` : " · All sections"}
                {" · "}
                {students.length} record{students.length === 1 ? "" : "s"} loaded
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
                Include inactive students
              </label>
              <div className="relative w-full sm:w-64">
                <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
                <Input
                  aria-label="Search student records"
                  placeholder="Search name, ID, roll..."
                  className="pl-9"
                  value={search}
                  onChange={(event) => setSearch(event.target.value)}
                />
              </div>
            </div>
          </CardHeader>
          <CardContent>
            {visibleStudents.length === 0 ? (
              <EmptyState
                title={
                  students.length === 0
                    ? "No students found"
                    : "No matching students"
                }
                description={
                  students.length === 0
                    ? "No student records match this department and section."
                    : showInactive
                      ? "Try a different name, college ID, or roll number."
                      : "Try another search or include inactive student records."
                }
              />
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full min-w-[900px] text-left text-sm">
                  <thead>
                    <tr className="border-b border-border text-xs uppercase tracking-wide text-muted-foreground">
                      <th scope="col" className="px-3 py-3 font-semibold">
                        Student
                      </th>
                      <th scope="col" className="px-3 py-3 font-semibold">
                        Roll number
                      </th>
                      <th scope="col" className="px-3 py-3 font-semibold">
                        Section
                      </th>
                      <th scope="col" className="px-3 py-3 font-semibold">
                        Academic year
                      </th>
                      <th scope="col" className="px-3 py-3 font-semibold">
                        Status
                      </th>
                      <th scope="col" className="px-3 py-3 text-right font-semibold">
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
                          <div className="flex items-center gap-3">
                            <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-primary/10 text-primary">
                              <UserRound className="h-4 w-4" />
                            </span>
                            <div className="min-w-0">
                              <p className="truncate font-medium text-foreground">
                                {student.full_name}
                              </p>
                              <p className="truncate text-xs text-muted-foreground">
                                {student.college_id}
                              </p>
                            </div>
                          </div>
                        </td>
                        <td className="px-3 py-4 font-mono text-xs">
                          {student.roll_number}
                        </td>
                        <td className="px-3 py-4">
                          <p className="font-medium">{student.section_name}</p>
                          <p className="text-xs text-muted-foreground">
                            {student.department_name}
                          </p>
                        </td>
                        <td className="px-3 py-4 text-muted-foreground">
                          <span className="inline-flex items-center gap-2">
                            <CalendarDays className="h-4 w-4" />
                            {student.academic_year_name}
                          </span>
                          <p className="pl-6 text-xs">
                            Semester {student.semester ?? "—"}
                          </p>
                        </td>
                        <td className="px-3 py-4">
                          <Badge
                            variant={student.is_active ? "success" : "warning"}
                          >
                            {student.is_active ? "Active" : "Inactive"}
                          </Badge>
                        </td>
                        <td className="px-3 py-4">
                          <div className="flex justify-end gap-1">
                            <Button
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
                            {student.is_active && (
                              <Button
                                variant="ghost"
                                size="icon"
                                className="text-red-600 hover:bg-red-50 hover:text-red-700"
                                aria-label={`Delete ${student.full_name}`}
                                title={`Delete ${student.full_name}`}
                                onClick={() =>
                                  setDialog({ kind: "deactivate", student })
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
                  Showing {visibleStudents.length} of {students.length} student
                  records
                </p>
              </div>
            )}
          </CardContent>
        </Card>
      )}

      {dialog?.kind === "create" && (
        <CreateStudentDialog
          key="create-student"
          departments={departments}
          sections={sections}
          isSaving={createStudent.isPending}
          onClose={() => setDialog(null)}
          onSubmit={(payload) => createStudent.mutate(payload)}
        />
      )}
      {dialog?.kind === "edit" && (
        <StudentEditorDialog
          key={dialog.student.student_id}
          student={dialog.student}
          departments={departments}
          sections={sections}
          isSaving={updateStudent.isPending}
          onClose={() => setDialog(null)}
          onSubmit={(payload) =>
            submitStudentUpdate(dialog.student.student_id, payload)
          }
        />
      )}
      {dialog?.kind === "deactivate" && (
        <DeactivateStudentDialog
          student={dialog.student}
          isDeactivating={deactivateStudent.isPending}
          onClose={() => setDialog(null)}
          onConfirm={() => deactivateStudent.mutate(dialog.student.student_id)}
        />
      )}
    </div>
  );
}

function CreateStudentDialog({
  departments,
  sections,
  isSaving,
  onClose,
  onSubmit,
}: {
  departments: Department[];
  sections: Section[];
  isSaving: boolean;
  onClose: () => void;
  onSubmit: (payload: CreateStudentInput) => void;
}) {
  const [collegeId, setCollegeId] = useState("");
  const [fullName, setFullName] = useState("");
  const [rollNumber, setRollNumber] = useState("");
  const [password, setPassword] = useState("");
  const [departmentId, setDepartmentId] = useState("");
  const [sectionId, setSectionId] = useState("");
  const [semester, setSemester] = useState("");
  const availableSections = sections.filter(
    (section) => section.department_id === departmentId
  );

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
            const normalizedCollegeId = collegeId.trim();
            const normalizedName = fullName.trim();
            const normalizedRollNumber = rollNumber.trim();
            if (
              normalizedCollegeId.length < 2 ||
              normalizedName.length < 2 ||
              normalizedRollNumber.length < 2
            ) {
              toast.error(
                "College ID, name, and roll number must each contain at least 2 characters."
              );
              return;
            }
            if (password.length < 12) {
              toast.error("Temporary password must contain at least 12 characters.");
              return;
            }
            onSubmit({
              college_id: normalizedCollegeId,
              full_name: normalizedName,
              password,
              roll_number: normalizedRollNumber,
              section_id: sectionId,
              semester: semester ? Number(semester) : null,
            });
          }}
        >
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <label htmlFor="new-student-college-id" className="text-sm font-medium">
                College ID
              </label>
              <Input
                id="new-student-college-id"
                autoFocus
                required
                minLength={2}
                maxLength={50}
                autoComplete="off"
                value={collegeId}
                onChange={(event) => setCollegeId(event.target.value)}
                disabled={isSaving}
              />
            </div>
            <div className="space-y-2">
              <label htmlFor="new-student-roll-number" className="text-sm font-medium">
                Roll number
              </label>
              <Input
                id="new-student-roll-number"
                required
                minLength={2}
                maxLength={50}
                value={rollNumber}
                onChange={(event) => setRollNumber(event.target.value)}
                disabled={isSaving}
              />
            </div>
          </div>
          <div className="space-y-2">
            <label htmlFor="new-student-name" className="text-sm font-medium">
              Full name
            </label>
            <Input
              id="new-student-name"
              required
              minLength={2}
              maxLength={150}
              autoComplete="name"
              value={fullName}
              onChange={(event) => setFullName(event.target.value)}
              disabled={isSaving}
            />
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <label htmlFor="new-student-department" className="text-sm font-medium">
                Department
              </label>
              <select
                id="new-student-department"
                className={SelectClassName()}
                value={departmentId}
                onChange={(event) => {
                  setDepartmentId(event.target.value);
                  setSectionId("");
                }}
                disabled={isSaving}
                required
              >
                <option value="">Select a department</option>
                {departments.map((department) => (
                  <option key={department.id} value={department.id}>
                    {department.name} ({department.code})
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-2">
              <label htmlFor="new-student-section" className="text-sm font-medium">
                Section
              </label>
              <select
                id="new-student-section"
                className={SelectClassName()}
                value={sectionId}
                onChange={(event) => setSectionId(event.target.value)}
                disabled={!departmentId || isSaving}
                required
              >
                <option value="">Select a section</option>
                {availableSections.map((section) => (
                  <option key={section.id} value={section.id}>
                    {section.name}
                    {section.academic_year_name
                      ? ` · ${section.academic_year_name}`
                      : ""}
                  </option>
                ))}
              </select>
            </div>
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <label htmlFor="new-student-semester" className="text-sm font-medium">
                Semester <span className="text-muted-foreground">(optional)</span>
              </label>
              <Input
                id="new-student-semester"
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
            <div className="space-y-2">
              <label htmlFor="new-student-password" className="text-sm font-medium">
                Temporary password
              </label>
              <Input
                id="new-student-password"
                type="password"
                required
                minLength={12}
                autoComplete="new-password"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                disabled={isSaving}
              />
              <p className="text-xs text-muted-foreground">
                At least 12 characters. The student must change it at first sign-in.
              </p>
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
            <Button type="submit" disabled={isSaving || !sectionId}>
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
  sections,
  isSaving,
  onClose,
  onSubmit,
}: {
  student: AdminStudent;
  departments: Department[];
  sections: Section[];
  isSaving: boolean;
  onClose: () => void;
  onSubmit: (payload: UpdateStudentInput) => void;
}) {
  const [fullName, setFullName] = useState(student.full_name);
  const [rollNumber, setRollNumber] = useState(student.roll_number);
  const [departmentId, setDepartmentId] = useState(student.department_id);
  const [sectionId, setSectionId] = useState(student.section_id);
  const [semester, setSemester] = useState(
    student.semester === null ? "" : String(student.semester)
  );
  const [isActive, setIsActive] = useState(student.is_active);
  const availableSections = sections.filter(
    (section) => section.department_id === departmentId
  );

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
              Update the student profile and academic placement.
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
          className="space-y-4 px-6 py-5"
          onSubmit={(event) => {
            event.preventDefault();
            const normalizedName = fullName.trim();
            const normalizedRollNumber = rollNumber.trim();
            if (normalizedName.length < 2 || normalizedRollNumber.length < 2) {
              toast.error(
                "Name and roll number must each contain at least 2 characters."
              );
              return;
            }
            onSubmit({
              full_name: normalizedName,
              roll_number: normalizedRollNumber,
              section_id: sectionId,
              semester: semester ? Number(semester) : null,
              is_active: isActive,
            });
          }}
        >
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <label htmlFor="student-full-name" className="text-sm font-medium">
                Full name
              </label>
              <Input
                id="student-full-name"
                autoFocus
                required
                minLength={2}
                maxLength={150}
                value={fullName}
                onChange={(event) => setFullName(event.target.value)}
                disabled={isSaving}
              />
            </div>
            <div className="space-y-2">
              <label htmlFor="student-roll-number" className="text-sm font-medium">
                Roll number
              </label>
              <Input
                id="student-roll-number"
                required
                minLength={2}
                maxLength={50}
                value={rollNumber}
                onChange={(event) => setRollNumber(event.target.value)}
                disabled={isSaving}
              />
            </div>
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <label htmlFor="student-department-edit" className="text-sm font-medium">
                Department
              </label>
              <select
                id="student-department-edit"
                className={SelectClassName()}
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
              <label htmlFor="student-section-edit" className="text-sm font-medium">
                Section
              </label>
              <select
                id="student-section-edit"
                className={SelectClassName()}
                value={sectionId}
                onChange={(event) => setSectionId(event.target.value)}
                disabled={isSaving}
                required
              >
                <option value="">Select a section</option>
                {availableSections.map((section) => (
                  <option key={section.id} value={section.id}>
                    {section.name}
                    {section.academic_year_name
                      ? ` · ${section.academic_year_name}`
                      : ""}
                  </option>
                ))}
              </select>
            </div>
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <label htmlFor="student-semester" className="text-sm font-medium">
                Semester <span className="text-muted-foreground">(optional)</span>
              </label>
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
            </div>
            <div className="space-y-2">
              <label htmlFor="student-status" className="text-sm font-medium">
                Account status
              </label>
              <select
                id="student-status"
                className={SelectClassName()}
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
            <Button type="submit" disabled={isSaving || !sectionId}>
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

function DeactivateStudentDialog({
  student,
  isDeactivating,
  onClose,
  onConfirm,
}: {
  student: AdminStudent;
  isDeactivating: boolean;
  onClose: () => void;
  onConfirm: () => void;
}) {
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4 backdrop-blur-sm">
      <section
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="deactivate-student-title"
        aria-describedby="deactivate-student-description"
        className="w-full max-w-md rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="p-6">
          <div className="mb-4 flex h-11 w-11 items-center justify-center rounded-full bg-red-50 text-red-600">
            <AlertTriangle className="h-5 w-5" />
          </div>
          <h3 id="deactivate-student-title" className="text-lg font-semibold">
            Delete {student.full_name}?
          </h3>
          <p
            id="deactivate-student-description"
            className="mt-2 text-sm leading-6 text-muted-foreground"
          >
            This delete action disables the student account but preserves the
            student record and permission history. An admin can reactivate the
            account later.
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
            <span>{isDeactivating ? "Deleting..." : "Delete student"}</span>
          </Button>
        </div>
      </section>
    </div>
  );
}
