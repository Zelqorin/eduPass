import { useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  AlertTriangle,
  LoaderCircle,
  RefreshCw,
  UserRound,
  UserRoundMinus,
  UserRoundPlus,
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
import { endpoints } from "@/lib/endpoints";
import type {
  AcademicYear,
  Department,
  Section,
  SectionFacultyAssignment,
} from "@/types/api";

type AssignmentFilter = {
  department_id: string;
  academic_year_id: string;
  section_id: string;
};

function SelectClassName() {
  return "h-10 w-full rounded-lg border border-input bg-card px-3 text-sm text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring disabled:cursor-not-allowed disabled:opacity-50";
}

export function FacultyAssignmentsPage() {
  const queryClient = useQueryClient();
  const [departmentId, setDepartmentId] = useState("");
  const [academicYearId, setAcademicYearId] = useState("");
  const [sectionId, setSectionId] = useState("");
  const [appliedFilter, setAppliedFilter] =
    useState<AssignmentFilter | null>(null);
  const [requestVersion, setRequestVersion] = useState(0);
  const [selectedFacultyId, setSelectedFacultyId] = useState("");
  const [assignmentToRevoke, setAssignmentToRevoke] =
    useState<SectionFacultyAssignment | null>(null);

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
  const optionsQuery = useQuery({
    queryKey: [
      "faculty-assignment-options",
      appliedFilter,
      requestVersion,
    ],
    queryFn: () => {
      if (!appliedFilter) {
        throw new Error(
          "Choose a department, academic year, and section before retrieving staff."
        );
      }
      return endpoints.facultyAssignments.options(
        appliedFilter.department_id,
        appliedFilter.academic_year_id,
        appliedFilter.section_id
      );
    },
    enabled: appliedFilter !== null,
  });

  const assignFaculty = useMutation({
    mutationFn: endpoints.facultyAssignments.assign,
    onSuccess: async (result) => {
      toast.success(result.message);
      setSelectedFacultyId("");
      await queryClient.invalidateQueries({
        queryKey: ["faculty-assignment-options"],
      });
    },
    onError: (error) => toast.error(error.message),
  });

  const revokeFaculty = useMutation({
    mutationFn: endpoints.facultyAssignments.revoke,
    onSuccess: async (result) => {
      toast.success(result.message);
      setAssignmentToRevoke(null);
      await queryClient.invalidateQueries({
        queryKey: ["faculty-assignment-options"],
      });
    },
    onError: (error) => toast.error(error.message),
  });

  const departments = departmentQuery.data ?? [];
  const academicYears = academicYearQuery.data ?? [];
  const sections = sectionQuery.data ?? [];
  const availableSections = useMemo(
    () =>
      sections.filter(
        (section) =>
          section.department_id === departmentId &&
          section.academic_year_id === academicYearId
      ),
    [academicYearId, departmentId, sections]
  );
  const options = optionsQuery.data;
  const loadedDepartment = departments.find(
    (department) => department.id === appliedFilter?.department_id
  );
  const loadedSection = sections.find(
    (section) => section.id === appliedFilter?.section_id
  );
  const loadedAcademicYear = academicYears.find(
    (year) => year.id === appliedFilter?.academic_year_id
  );
  const assignedFaculty = options?.assigned_faculty ?? [];
  const unassignedFaculty = options?.unassigned_faculty ?? [];
  const sectionHasAssignment = assignedFaculty.length > 0;

  const retrieveFaculty = () => {
    if (!departmentId || !academicYearId || !sectionId) {
      toast.error("Select a department, academic year, and section.");
      return;
    }
    setAppliedFilter({
      department_id: departmentId,
      academic_year_id: academicYearId,
      section_id: sectionId,
    });
    setSelectedFacultyId("");
    setRequestVersion((version) => version + 1);
  };

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Institution"
        title="Faculty Assignments"
        description="Assign an unassigned department faculty member to a section, or revoke an existing assignment."
        actions={
          <Button
            variant="outline"
            size="sm"
            onClick={() => {
              void departmentQuery.refetch();
              void academicYearQuery.refetch();
              void sectionQuery.refetch();
              if (appliedFilter) {
                setRequestVersion((version) => version + 1);
              }
            }}
            disabled={
              departmentQuery.isFetching ||
              academicYearQuery.isFetching ||
              sectionQuery.isFetching ||
              optionsQuery.isFetching
            }
          >
            <RefreshCw
              className={`h-3.5 w-3.5 ${
                departmentQuery.isFetching ||
                academicYearQuery.isFetching ||
                sectionQuery.isFetching ||
                optionsQuery.isFetching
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
          <CardTitle>Select department, year, and section</CardTitle>
          <CardDescription>
            Available faculty have no section assignment in the selected
            department and academic year.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          {(departmentQuery.isError ||
            academicYearQuery.isError ||
            sectionQuery.isError) && (
            <ErrorState
              title="Academic selections could not be loaded"
              message="Check the department and section endpoints, then retry."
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
                htmlFor="assignment-department"
                className="text-sm font-medium"
              >
                Department
              </label>
              <select
                id="assignment-department"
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
                {departments.map((department: Department) => (
                  <option key={department.id} value={department.id}>
                    {department.name} ({department.code})
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-2">
              <label
                htmlFor="assignment-academic-year"
                className="text-sm font-medium"
              >
                Academic year
              </label>
              <select
                id="assignment-academic-year"
                className={SelectClassName()}
                value={academicYearId}
                onChange={(event) => {
                  setAcademicYearId(event.target.value);
                  setSectionId("");
                }}
                disabled={
                  !departmentId ||
                  academicYearQuery.isLoading ||
                  academicYearQuery.isError
                }
              >
                <option value="">Select an academic year</option>
                {academicYears.map((year: AcademicYear) => (
                  <option key={year.id} value={year.id}>
                    {year.name}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-2">
              <label
                htmlFor="assignment-section"
                className="text-sm font-medium"
              >
                Section
              </label>
              <select
                id="assignment-section"
                className={SelectClassName()}
                value={sectionId}
                onChange={(event) => setSectionId(event.target.value)}
                disabled={
                  !departmentId ||
                  !academicYearId ||
                  sectionQuery.isLoading ||
                  sectionQuery.isError
                }
              >
                <option value="">
                  {academicYearId
                    ? "Select a section"
                    : "Select a department and year first"}
                </option>
                {availableSections.map((section: Section) => (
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
              onClick={retrieveFaculty}
              disabled={
                !departmentId ||
                !academicYearId ||
                !sectionId ||
                optionsQuery.isFetching
              }
              className="w-full md:w-auto"
            >
              {optionsQuery.isFetching ? (
                <LoaderCircle className="h-4 w-4 animate-spin" />
              ) : (
                <UserRound className="h-4 w-4" />
              )}
              <span>Retrieve assignment options</span>
            </Button>
          </div>
        </CardContent>
      </Card>

      {!appliedFilter && (
        <EmptyState
          title="Choose a department, academic year, and section"
          description="Retrieve the section to see its current faculty assignment and eligible faculty members."
        />
      )}

      {appliedFilter && optionsQuery.isLoading && (
        <Card>
          <CardContent className="space-y-3 p-5">
            <div className="h-4 w-48 animate-pulse rounded bg-muted" />
            <div className="h-12 animate-pulse rounded-lg bg-muted" />
            <div className="h-12 animate-pulse rounded-lg bg-muted" />
          </CardContent>
        </Card>
      )}

      {optionsQuery.isError && (
        <ErrorState
          title="Faculty assignments could not be loaded"
          message={
            optionsQuery.error instanceof Error
              ? optionsQuery.error.message
              : "The faculty assignment endpoint could not be reached."
          }
          onRetry={() => setRequestVersion((version) => version + 1)}
        />
      )}

      {appliedFilter && options && !optionsQuery.isError && (
        <>
          <Card>
            <CardHeader>
              <CardTitle>Assign faculty to section</CardTitle>
              <CardDescription>
                {loadedDepartment?.name ?? "Selected department"}
                {loadedAcademicYear ? ` · ${loadedAcademicYear.name}` : ""}
                {loadedSection ? ` · Section ${loadedSection.name}` : ""}
                {" · "}
                {unassignedFaculty.length} eligible faculty member
                {unassignedFaculty.length === 1 ? "" : "s"}
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              {sectionHasAssignment ? (
                <p className="rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900">
                  This section already has a faculty assignment. Revoke it
                  before granting the section to another faculty member.
                </p>
              ) : unassignedFaculty.length === 0 ? (
                <EmptyState
                  title="No unassigned faculty available"
                  description="No active faculty without a section assignment is available in this department."
                />
              ) : (
                <div className="grid gap-4 md:grid-cols-[1fr_auto] md:items-end">
                  <div className="space-y-2">
                    <label
                      htmlFor="assignment-faculty"
                      className="text-sm font-medium"
                    >
                      Faculty member
                    </label>
                    <select
                      id="assignment-faculty"
                      className={SelectClassName()}
                      value={selectedFacultyId}
                      onChange={(event) =>
                        setSelectedFacultyId(event.target.value)
                      }
                      disabled={assignFaculty.isPending}
                    >
                      <option value="">Select an unassigned faculty member</option>
                      {unassignedFaculty.map((faculty) => (
                        <option
                          key={faculty.faculty_id}
                          value={faculty.faculty_id}
                        >
                          {faculty.full_name} · {faculty.employee_id ?? faculty.college_id}
                        </option>
                      ))}
                    </select>
                  </div>
                  <Button
                    onClick={() => {
                      if (!selectedFacultyId) {
                        toast.error("Select a faculty member to assign.");
                        return;
                      }
                      assignFaculty.mutate({
                        faculty_id: selectedFacultyId,
                        academic_year_id: appliedFilter.academic_year_id,
                        section_id: appliedFilter.section_id,
                      });
                    }}
                    disabled={
                      !selectedFacultyId ||
                      assignFaculty.isPending ||
                      sectionHasAssignment
                    }
                    className="w-full md:w-auto"
                  >
                    {assignFaculty.isPending ? (
                      <LoaderCircle className="h-4 w-4 animate-spin" />
                    ) : (
                      <UserRoundPlus className="h-4 w-4" />
                    )}
                    <span>
                      {assignFaculty.isPending
                        ? "Assigning..."
                        : "Grant assignment"}
                    </span>
                  </Button>
                </div>
              )}
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>Current section assignment</CardTitle>
              <CardDescription>
                Revoke removes only the selected section mapping; faculty and
                academic records remain unchanged.
              </CardDescription>
            </CardHeader>
            <CardContent>
              {assignedFaculty.length === 0 ? (
                <EmptyState
                  title="No faculty assigned"
                  description="This section is ready for an eligible faculty member."
                />
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full min-w-[600px] text-left text-sm">
                    <thead>
                      <tr className="border-b border-border text-xs uppercase tracking-wide text-muted-foreground">
                        <th scope="col" className="px-3 py-3 font-semibold">
                          Faculty member
                        </th>
                        <th scope="col" className="px-3 py-3 font-semibold">
                          Employee ID
                        </th>
                        <th scope="col" className="px-3 py-3 font-semibold">
                          Status
                        </th>
                        <th
                          scope="col"
                          className="px-3 py-3 text-right font-semibold"
                        >
                          Action
                        </th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-border">
                      {assignedFaculty.map((assignment) => (
                        <tr key={assignment.assignment_id}>
                          <td className="px-3 py-4">
                            <div className="flex items-center gap-3">
                              <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-primary/10 text-primary">
                                <UserRound className="h-4 w-4" />
                              </span>
                              <div>
                                <p className="font-medium">
                                  {assignment.full_name}
                                </p>
                                <p className="text-xs text-muted-foreground">
                                  {assignment.college_id}
                                </p>
                              </div>
                            </div>
                          </td>
                          <td className="px-3 py-4 font-mono text-xs">
                            {assignment.employee_id ?? "—"}
                          </td>
                          <td className="px-3 py-4">
                            <Badge
                              variant={
                                assignment.is_active ? "success" : "warning"
                              }
                            >
                              {assignment.is_active ? "Active" : "Inactive"}
                            </Badge>
                          </td>
                          <td className="px-3 py-4">
                            <div className="flex justify-end">
                              <Button
                                variant="outline"
                                size="sm"
                                className="text-red-600 hover:bg-red-50 hover:text-red-700"
                                onClick={() =>
                                  setAssignmentToRevoke(assignment)
                                }
                                disabled={revokeFaculty.isPending}
                              >
                                <UserRoundMinus className="h-4 w-4" />
                                <span>Revoke</span>
                              </Button>
                            </div>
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

      {assignmentToRevoke && (
        <RevokeAssignmentDialog
          assignment={assignmentToRevoke}
          isRevoking={revokeFaculty.isPending}
          onClose={() => setAssignmentToRevoke(null)}
          onConfirm={() =>
            revokeFaculty.mutate(assignmentToRevoke.assignment_id)
          }
        />
      )}
    </div>
  );
}

function RevokeAssignmentDialog({
  assignment,
  isRevoking,
  onClose,
  onConfirm,
}: {
  assignment: SectionFacultyAssignment;
  isRevoking: boolean;
  onClose: () => void;
  onConfirm: () => void;
}) {
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4 backdrop-blur-sm">
      <section
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="revoke-assignment-title"
        aria-describedby="revoke-assignment-description"
        className="w-full max-w-md rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="p-6">
          <div className="mb-4 flex h-11 w-11 items-center justify-center rounded-full bg-amber-50 text-amber-700">
            <AlertTriangle className="h-5 w-5" />
          </div>
          <h3 id="revoke-assignment-title" className="text-lg font-semibold">
            Revoke {assignment.full_name}&apos;s assignment?
          </h3>
          <p
            id="revoke-assignment-description"
            className="mt-2 text-sm leading-6 text-muted-foreground"
          >
            This removes the faculty-to-section mapping only. It does not
            delete the faculty account, section, or academic records.
          </p>
        </div>
        <div className="flex flex-col-reverse gap-2 border-t border-border bg-muted/30 px-6 py-4 sm:flex-row sm:justify-end">
          <Button
            variant="outline"
            onClick={onClose}
            disabled={isRevoking}
          >
            Cancel
          </Button>
          <Button
            variant="destructive"
            onClick={onConfirm}
            disabled={isRevoking}
          >
            {isRevoking ? (
              <LoaderCircle className="h-4 w-4 animate-spin" />
            ) : (
              <UserRoundMinus className="h-4 w-4" />
            )}
            <span>{isRevoking ? "Revoking..." : "Revoke assignment"}</span>
          </Button>
        </div>
      </section>
    </div>
  );
}
