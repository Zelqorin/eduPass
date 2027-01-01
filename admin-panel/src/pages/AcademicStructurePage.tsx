import { useEffect, useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  AlertTriangle,
  CalendarDays,
  CheckCircle2,
  Layers,
  LoaderCircle,
  Pencil,
  Plus,
  Power,
  RefreshCw,
  Search,
  Trash2,
  Users,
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
  AcademicYearInput,
  Department,
  Section,
  SectionInput,
} from "@/types/api";

type ActiveTab = "years" | "sections";

type DialogState =
  | { kind: "create-year" }
  | { kind: "edit-year"; year: AcademicYear }
  | { kind: "toggle-year"; year: AcademicYear }
  | { kind: "delete-year"; year: AcademicYear }
  | { kind: "create-section" }
  | { kind: "edit-section"; section: Section }
  | { kind: "delete-section"; section: Section }
  | null;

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

function formatDate(value: string | null | undefined): string {
  if (!value) return "—";
  const parsed = new Date(value.length === 10 ? `${value}T00:00:00Z` : value);
  if (Number.isNaN(parsed.getTime())) return "—";
  return new Intl.DateTimeFormat(undefined, {
    year: "numeric",
    month: "short",
    day: "numeric",
    timeZone: value.length === 10 ? "UTC" : undefined,
  }).format(parsed);
}

export function AcademicStructurePage() {
  const queryClient = useQueryClient();
  const [activeTab, setActiveTab] = useState<ActiveTab>("years");
  const [departmentFilter, setDepartmentFilter] = useState("");
  const [yearFilter, setYearFilter] = useState("");
  const [sectionSearch, setSectionSearch] = useState("");
  const [dialog, setDialog] = useState<DialogState>(null);

  const departmentsQuery = useQuery({
    queryKey: ["departments"],
    queryFn: endpoints.academic.departments,
  });
  const yearsQuery = useQuery({
    queryKey: ["academic-years"],
    queryFn: endpoints.academic.academicYears,
  });
  const sectionsQuery = useQuery({
    queryKey: ["sections"],
    queryFn: () => endpoints.academic.sections(),
  });

  const invalidateAll = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ["academic-years"] }),
      queryClient.invalidateQueries({ queryKey: ["sections"] }),
      queryClient.invalidateQueries({ queryKey: ["academic-sections"] }),
      queryClient.invalidateQueries({ queryKey: ["dashboard", "admin"] }),
      queryClient.invalidateQueries({ queryKey: ["admin-students"] }),
      queryClient.invalidateQueries({ queryKey: ["departments"] }),
    ]);
  };

  const createYear = useMutation({
    mutationFn: endpoints.academic.createAcademicYear,
    onSuccess: async (created) => {
      const sectionCount = created.section_count ?? 0;
      toast.success(
        sectionCount > 0
          ? `Academic year created with ${sectionCount} ${sectionCount === 1 ? "section" : "sections"}.`
          : "Academic year created successfully."
      );
      setDialog(null);
      await invalidateAll();
    },
    onError: (error) => toast.error(error.message),
  });

  const updateYear = useMutation({
    mutationFn: ({ id, payload }: { id: string; payload: AcademicYearInput }) =>
      endpoints.academic.updateAcademicYear(id, payload),
    onSuccess: async () => {
      toast.success("Academic year updated successfully.");
      setDialog(null);
      await invalidateAll();
    },
    onError: (error) => toast.error(error.message),
  });

  const toggleYearStatus = useMutation({
    mutationFn: ({ id, is_active }: { id: string; is_active: boolean }) =>
      endpoints.academic.setAcademicYearStatus(id, is_active),
    onSuccess: async (updated) => {
      toast.success(
        updated.is_active
          ? `${updated.name} activated.`
          : `${updated.name} deactivated.`
      );
      setDialog(null);
      await invalidateAll();
    },
    onError: (error) => toast.error(error.message),
  });

  const deleteYear = useMutation({
    mutationFn: endpoints.academic.deleteAcademicYear,
    onSuccess: async () => {
      toast.success("Academic year deleted successfully.");
      setDialog(null);
      await invalidateAll();
    },
    onError: (error) => toast.error(error.message),
  });

  const createSection = useMutation({
    mutationFn: endpoints.academic.createSection,
    onSuccess: async () => {
      toast.success("Section created successfully.");
      setDialog(null);
      await invalidateAll();
    },
    onError: (error) => toast.error(error.message),
  });

  const updateSection = useMutation({
    mutationFn: ({ id, payload }: { id: string; payload: SectionInput }) =>
      endpoints.academic.updateSection(id, payload),
    onSuccess: async () => {
      toast.success("Section updated successfully.");
      setDialog(null);
      await invalidateAll();
    },
    onError: (error) => toast.error(error.message),
  });

  const deleteSection = useMutation({
    mutationFn: endpoints.academic.deleteSection,
    onSuccess: async () => {
      toast.success("Section deleted successfully.");
      setDialog(null);
      await invalidateAll();
    },
    onError: (error) => toast.error(error.message),
  });

  const departments = departmentsQuery.data ?? [];
  const years = yearsQuery.data ?? [];
  const sections = sectionsQuery.data ?? [];

  const deptNameById = useMemo(
    () => Object.fromEntries(departments.map((d) => [d.id, d.name])),
    [departments]
  );
  const yearNameById = useMemo(
    () => Object.fromEntries(years.map((y) => [y.id, y.name])),
    [years]
  );

  const visibleSections = useMemo(() => {
    const normalized = sectionSearch.trim().toLocaleLowerCase();
    return sections.filter((section) => {
      if (departmentFilter && section.department_id !== departmentFilter) {
        return false;
      }
      if (yearFilter && section.academic_year_id !== yearFilter) return false;
      if (!normalized) return true;
      const deptName =
        section.department_name ?? deptNameById[section.department_id] ?? "";
      const yearName =
        section.academic_year_name ?? yearNameById[section.academic_year_id] ?? "";
      return `${section.name} ${deptName} ${yearName}`
        .toLocaleLowerCase()
        .includes(normalized);
    });
  }, [sections, departmentFilter, yearFilter, sectionSearch, deptNameById, yearNameById]);

  const activeYearsCount = years.filter((y) => y.is_active).length;
  const totalStudents = sections.reduce(
    (sum, s) => sum + (s.student_count ?? 0),
    0
  );
  const isFetching =
    departmentsQuery.isFetching ||
    yearsQuery.isFetching ||
    sectionsQuery.isFetching;

  const hasSectionFilters =
    Boolean(departmentFilter) ||
    Boolean(yearFilter) ||
    Boolean(sectionSearch.trim());

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Institution"
        title="Academic Structure"
        description="Manage academic years and sections across all departments."
        actions={
          <>
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => {
                void departmentsQuery.refetch();
                void yearsQuery.refetch();
                void sectionsQuery.refetch();
              }}
              disabled={isFetching}
            >
              <RefreshCw
                className={`h-3.5 w-3.5 ${isFetching ? "animate-spin" : ""}`}
              />
              <span>Refresh</span>
            </Button>
            <Button
              type="button"
              size="sm"
              onClick={() =>
                setDialog(
                  activeTab === "years"
                    ? { kind: "create-year" }
                    : { kind: "create-section" }
                )
              }
            >
              <Plus className="h-4 w-4" />
              <span>
                {activeTab === "years" ? "Add academic year" : "Add section"}
              </span>
            </Button>
          </>
        }
      />

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <MetricCard
          label="Academic years"
          value={yearsQuery.isLoading ? "—" : years.length}
          icon={CalendarDays}
        />
        <MetricCard
          label="Active years"
          value={yearsQuery.isLoading ? "—" : activeYearsCount}
          icon={CheckCircle2}
          accentClass="bg-emerald-50 text-emerald-700"
        />
        <MetricCard
          label="Total sections"
          value={sectionsQuery.isLoading ? "—" : sections.length}
          icon={Layers}
          accentClass="bg-indigo-50 text-indigo-700"
        />
        <MetricCard
          label="Total students"
          value={sectionsQuery.isLoading ? "—" : totalStudents}
          icon={Users}
          accentClass="bg-sky-50 text-sky-700"
        />
      </div>

      <div
        role="tablist"
        aria-label="Academic structure sections"
        className="inline-flex rounded-xl border bg-muted/40 p-1"
      >
        <button
          id="tab-years"
          type="button"
          role="tab"
          aria-selected={activeTab === "years"}
          aria-controls="panel-years"
          onClick={() => setActiveTab("years")}
          className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition-colors ${
            activeTab === "years"
              ? "bg-background text-foreground shadow-sm"
              : "text-muted-foreground hover:text-foreground"
          }`}
        >
          <CalendarDays className="h-4 w-4" aria-hidden="true" />
          <span>Academic Years</span>
          <Badge variant="outline" className="ml-1">
            {years.length}
          </Badge>
        </button>
        <button
          id="tab-sections"
          type="button"
          role="tab"
          aria-selected={activeTab === "sections"}
          aria-controls="panel-sections"
          onClick={() => setActiveTab("sections")}
          className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition-colors ${
            activeTab === "sections"
              ? "bg-background text-foreground shadow-sm"
              : "text-muted-foreground hover:text-foreground"
          }`}
        >
          <Layers className="h-4 w-4" aria-hidden="true" />
          <span>Sections</span>
          <Badge variant="outline" className="ml-1">
            {sections.length}
          </Badge>
        </button>
      </div>

      {activeTab === "years" && (
        <section id="panel-years" role="tabpanel" aria-labelledby="tab-years">
          <Card>
            <CardHeader>
              <CardTitle>Academic years</CardTitle>
              <CardDescription>
                Configure academic cycles and control which years are active.
              </CardDescription>
            </CardHeader>
            <CardContent>
              {yearsQuery.isLoading && (
                <div
                  className="space-y-3"
                  role="status"
                  aria-busy="true"
                  aria-label="Loading academic years"
                >
                  {Array.from({ length: 4 }).map((_, i) => (
                    <Skeleton key={i} className="h-14 w-full rounded-lg" />
                  ))}
                </div>
              )}

              {yearsQuery.isError && !yearsQuery.data && (
                <ErrorState
                  title="Academic years could not be loaded"
                  message={
                    yearsQuery.error instanceof Error
                      ? yearsQuery.error.message
                      : "Could not load academic years."
                  }
                  onRetry={() => void yearsQuery.refetch()}
                />
              )}

              {!yearsQuery.isLoading && !yearsQuery.isError && years.length === 0 && (
                <EmptyState
                  title="No academic years yet"
                  description="Create your first academic year to begin adding sections."
                />
              )}

              {!yearsQuery.isLoading && years.length > 0 && (
                <div className="overflow-x-auto">
                  <table className="w-full min-w-[700px] text-left text-sm">
                    <thead>
                      <tr className="border-b border-border text-xs uppercase tracking-wide text-muted-foreground">
                        <th scope="col" className="px-3 py-3 font-semibold">
                          Academic year
                        </th>
                        <th scope="col" className="px-3 py-3 font-semibold">
                          Start date
                        </th>
                        <th scope="col" className="px-3 py-3 font-semibold">
                          End date
                        </th>
                        <th scope="col" className="px-3 py-3 font-semibold">
                          Sections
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
                      {years.map((year) => (
                        <tr
                          key={year.id}
                          className="transition-colors hover:bg-muted/40"
                        >
                          <td className="px-3 py-4 font-medium text-foreground">
                            {year.name}
                          </td>
                          <td className="px-3 py-4 text-muted-foreground">
                            {formatDate(year.start_date)}
                          </td>
                          <td className="px-3 py-4 text-muted-foreground">
                            {formatDate(year.end_date)}
                          </td>
                          <td className="px-3 py-4">
                            <Badge variant="outline">
                              {year.section_count ?? 0} sections
                            </Badge>
                          </td>
                          <td className="px-3 py-4">
                            <Badge
                              className={
                                year.is_active
                                  ? "bg-emerald-50 text-emerald-700 hover:bg-emerald-50"
                                  : "bg-red-50 text-red-700 hover:bg-red-50"
                              }
                            >
                              {year.is_active ? "Active" : "Inactive"}
                            </Badge>
                          </td>
                          <td className="px-3 py-4">
                            <div className="flex justify-end gap-1">
                              <Button
                                type="button"
                                variant="ghost"
                                size="icon"
                                aria-label={`Edit ${year.name}`}
                                title={`Edit ${year.name}`}
                                onClick={() =>
                                  setDialog({ kind: "edit-year", year })
                                }
                              >
                                <Pencil className="h-4 w-4" />
                              </Button>
                              <Button
                                type="button"
                                variant="ghost"
                                size="icon"
                                className={
                                  year.is_active
                                    ? "text-amber-600 hover:bg-amber-50 hover:text-amber-700"
                                    : "text-emerald-600 hover:bg-emerald-50 hover:text-emerald-700"
                                }
                                aria-label={
                                  year.is_active
                                    ? `Deactivate ${year.name}`
                                    : `Activate ${year.name}`
                                }
                                title={
                                  year.is_active ? "Deactivate" : "Activate"
                                }
                                onClick={() =>
                                  setDialog({ kind: "toggle-year", year })
                                }
                              >
                                <Power className="h-4 w-4" />
                              </Button>
                              <Button
                                type="button"
                                variant="ghost"
                                size="icon"
                                className="text-red-600 hover:bg-red-50 hover:text-red-700"
                                aria-label={`Delete ${year.name}`}
                                title={`Delete ${year.name}`}
                                onClick={() =>
                                  setDialog({ kind: "delete-year", year })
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
                </div>
              )}
            </CardContent>
          </Card>
        </section>
      )}

      {activeTab === "sections" && (
        <section
          id="panel-sections"
          role="tabpanel"
          aria-labelledby="tab-sections"
        >
          <Card>
            <CardHeader className="gap-4 lg:flex-row lg:items-center lg:justify-between">
              <div className="space-y-1.5">
                <CardTitle>Sections</CardTitle>
                <CardDescription>
                  View and manage sections with department, academic year, and
                  enrolled student count.
                </CardDescription>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <select
                  aria-label="Filter sections by department"
                  className="h-9 rounded-lg border border-input bg-card px-3 text-xs text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
                  value={departmentFilter}
                  onChange={(event) => setDepartmentFilter(event.target.value)}
                >
                  <option value="">All departments</option>
                  {departments.map((dept) => (
                    <option key={dept.id} value={dept.id}>
                      {dept.name} ({dept.code})
                    </option>
                  ))}
                </select>
                <select
                  aria-label="Filter sections by academic year"
                  className="h-9 rounded-lg border border-input bg-card px-3 text-xs text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
                  value={yearFilter}
                  onChange={(event) => setYearFilter(event.target.value)}
                >
                  <option value="">All academic years</option>
                  {years.map((year) => (
                    <option key={year.id} value={year.id}>
                      {year.name}
                    </option>
                  ))}
                </select>
                <div className="relative w-full sm:w-52">
                  <Search
                    className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground"
                    aria-hidden="true"
                  />
                  <Input
                    aria-label="Search sections"
                    placeholder="Search sections..."
                    className="h-9 pl-9 pr-8 text-xs"
                    value={sectionSearch}
                    onChange={(event) => setSectionSearch(event.target.value)}
                  />
                  {sectionSearch && (
                    <button
                      type="button"
                      aria-label="Clear search"
                      onClick={() => setSectionSearch("")}
                      className="absolute right-2.5 top-1/2 -translate-y-1/2 text-muted-foreground hover:text-foreground"
                    >
                      <X className="h-3.5 w-3.5" />
                    </button>
                  )}
                </div>
              </div>
            </CardHeader>

            <CardContent>
              {sectionsQuery.isLoading && (
                <div
                  className="space-y-3"
                  role="status"
                  aria-busy="true"
                  aria-label="Loading sections"
                >
                  {Array.from({ length: 4 }).map((_, i) => (
                    <Skeleton key={i} className="h-14 w-full rounded-lg" />
                  ))}
                </div>
              )}

              {sectionsQuery.isError && !sectionsQuery.data && (
                <ErrorState
                  title="Sections could not be loaded"
                  message={
                    sectionsQuery.error instanceof Error
                      ? sectionsQuery.error.message
                      : "Could not load sections."
                  }
                  onRetry={() => void sectionsQuery.refetch()}
                />
              )}

              {!sectionsQuery.isLoading &&
                sectionsQuery.data &&
                visibleSections.length === 0 && (
                  <div className="space-y-3">
                    <EmptyState
                      title={
                        sections.length === 0
                          ? "No sections found"
                          : "No matching sections"
                      }
                      description={
                        sections.length === 0
                          ? "Create a section after configuring departments and academic years."
                          : "Try adjusting your filters or search query."
                      }
                    />
                    {hasSectionFilters && (
                      <div className="flex justify-center">
                        <Button
                          type="button"
                          variant="outline"
                          size="sm"
                          onClick={() => {
                            setDepartmentFilter("");
                            setYearFilter("");
                            setSectionSearch("");
                          }}
                        >
                          Clear filters
                        </Button>
                      </div>
                    )}
                  </div>
                )}

              {!sectionsQuery.isLoading && visibleSections.length > 0 && (
                <div className="overflow-x-auto">
                  <table className="w-full min-w-[740px] text-left text-sm">
                    <thead>
                      <tr className="border-b border-border text-xs uppercase tracking-wide text-muted-foreground">
                        <th scope="col" className="px-3 py-3 font-semibold">
                          Section name
                        </th>
                        <th scope="col" className="px-3 py-3 font-semibold">
                          Department
                        </th>
                        <th scope="col" className="px-3 py-3 font-semibold">
                          Academic year
                        </th>
                        <th scope="col" className="px-3 py-3 font-semibold">
                          Student count
                        </th>
                        <th scope="col" className="px-3 py-3 font-semibold">
                          CRs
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
                      {visibleSections.map((section) => (
                        <tr
                          key={section.id}
                          className="transition-colors hover:bg-muted/40"
                        >
                          <td className="px-3 py-4">
                            <Badge variant="outline" className="font-semibold">
                              {section.name}
                            </Badge>
                          </td>
                          <td className="px-3 py-4 text-foreground">
                            {section.department_name ??
                              deptNameById[section.department_id] ??
                              "—"}
                          </td>
                          <td className="px-3 py-4 text-muted-foreground">
                            {section.academic_year_name ??
                              yearNameById[section.academic_year_id] ??
                              "—"}
                          </td>
                          <td className="px-3 py-4">
                            <span className="inline-flex items-center gap-1.5 font-medium">
                              <Users
                                className="h-3.5 w-3.5 text-muted-foreground"
                                aria-hidden="true"
                              />
                              {section.student_count ?? 0}
                            </span>
                          </td>
                          <td className="px-3 py-4 text-muted-foreground">
                            {section.cr_count ?? 0} / 2
                          </td>
                          <td className="px-3 py-4">
                            <div className="flex justify-end gap-1">
                              <Button
                                type="button"
                                variant="ghost"
                                size="icon"
                                aria-label={`Edit section ${section.name}`}
                                title={`Edit section ${section.name}`}
                                onClick={() =>
                                  setDialog({ kind: "edit-section", section })
                                }
                              >
                                <Pencil className="h-4 w-4" />
                              </Button>
                              <Button
                                type="button"
                                variant="ghost"
                                size="icon"
                                className="text-red-600 hover:bg-red-50 hover:text-red-700"
                                aria-label={`Delete section ${section.name}`}
                                title={`Delete section ${section.name}`}
                                onClick={() =>
                                  setDialog({ kind: "delete-section", section })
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
                    Showing {visibleSections.length} of {sections.length}{" "}
                    sections
                  </p>
                </div>
              )}
            </CardContent>
          </Card>
        </section>
      )}

      {(dialog?.kind === "create-year" || dialog?.kind === "edit-year") && (
        <AcademicYearFormDialog
          key={dialog.kind === "edit-year" ? dialog.year.id : "new-year"}
          year={dialog.kind === "edit-year" ? dialog.year : undefined}
          departments={departments}
          isSaving={createYear.isPending || updateYear.isPending}
          onClose={() => setDialog(null)}
          onSubmit={(payload) => {
            if (dialog.kind === "create-year") {
              createYear.mutate(payload);
            } else {
              updateYear.mutate({ id: dialog.year.id, payload });
            }
          }}
        />
      )}

      {dialog?.kind === "toggle-year" && (
        <ConfirmActionDialog
          title={
            dialog.year.is_active
              ? `Deactivate ${dialog.year.name}?`
              : `Activate ${dialog.year.name}?`
          }
          description={
            dialog.year.is_active
              ? "Deactivating keeps all linked sections and student records intact while marking this academic year inactive."
              : "Reactivating marks this academic year active again across the system."
          }
          confirmLabel={dialog.year.is_active ? "Deactivate" : "Activate"}
          destructive={dialog.year.is_active}
          isPending={toggleYearStatus.isPending}
          onClose={() => setDialog(null)}
          onConfirm={() =>
            toggleYearStatus.mutate({
              id: dialog.year.id,
              is_active: !dialog.year.is_active,
            })
          }
        />
      )}

      {dialog?.kind === "delete-year" && (
        <ConfirmActionDialog
          title={`Delete ${dialog.year.name}?`}
          description="Only academic years with no linked sections can be deleted."
          confirmLabel="Delete year"
          destructive
          isPending={deleteYear.isPending}
          onClose={() => setDialog(null)}
          onConfirm={() => deleteYear.mutate(dialog.year.id)}
        />
      )}

      {(dialog?.kind === "create-section" ||
        dialog?.kind === "edit-section") && (
        <SectionFormDialog
          key={
            dialog.kind === "edit-section" ? dialog.section.id : "new-section"
          }
          section={dialog.kind === "edit-section" ? dialog.section : undefined}
          departments={departments}
          years={years}
          isSaving={createSection.isPending || updateSection.isPending}
          onClose={() => setDialog(null)}
          onSubmit={(payload) => {
            if (dialog.kind === "create-section") {
              createSection.mutate(payload);
            } else {
              updateSection.mutate({ id: dialog.section.id, payload });
            }
          }}
        />
      )}

      {dialog?.kind === "delete-section" && (
        <ConfirmActionDialog
          title={`Delete Section ${dialog.section.name}?`}
          description="Only sections with no enrolled students or permission history can be deleted."
          confirmLabel="Delete section"
          destructive
          isPending={deleteSection.isPending}
          onClose={() => setDialog(null)}
          onConfirm={() => deleteSection.mutate(dialog.section.id)}
        />
      )}
    </div>
  );
}

function AcademicYearFormDialog({
  year,
  departments,
  isSaving,
  onClose,
  onSubmit,
}: {
  year?: AcademicYear;
  departments: Department[];
  isSaving: boolean;
  onClose: () => void;
  onSubmit: (payload: AcademicYearInput) => void;
}) {
  const [name, setName] = useState(year?.name ?? "");
  const [startDate, setStartDate] = useState(year?.start_date ?? "");
  const [endDate, setEndDate] = useState(year?.end_date ?? "");
  const [isActive, setIsActive] = useState(year?.is_active ?? true);
  const [pendingSections, setPendingSections] = useState<
    Array<{ department_id: string; name: string }>
  >([]);
  const [sectionDepartmentId, setSectionDepartmentId] = useState("");
  const [sectionNamesInput, setSectionNamesInput] = useState("");
  const [sectionError, setSectionError] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const deptById = useMemo(
    () => Object.fromEntries(departments.map((d) => [d.id, d])),
    [departments]
  );

  useEscapeToClose(!isSaving, onClose);

  const parseDraftSections = (
    deptId: string,
    rawNames: string,
    existing: Array<{ department_id: string; name: string }>
  ):
    | { ok: true; added: Array<{ department_id: string; name: string }> }
    | { ok: false; message: string } => {
    const tokens = rawNames
      .split(",")
      .map((part) => part.trim().toUpperCase())
      .filter(Boolean);

    if (!deptId) {
      return { ok: false, message: "Select a department for the section(s)." };
    }
    if (tokens.length === 0) {
      return {
        ok: false,
        message: "Enter at least one section name (e.g. A or A, B, C).",
      };
    }

    const existingKeys = new Set(
      existing.map((s) => `${s.department_id}::${s.name}`)
    );
    const added: Array<{ department_id: string; name: string }> = [];
    for (const token of tokens) {
      if (token.length > 20) {
        return {
          ok: false,
          message: `Section name "${token}" must be 20 characters or fewer.`,
        };
      }
      const key = `${deptId}::${token}`;
      if (existingKeys.has(key)) {
        continue;
      }
      existingKeys.add(key);
      added.push({ department_id: deptId, name: token });
    }

    if (added.length === 0) {
      return {
        ok: false,
        message: "All entered sections are already added for this department.",
      };
    }

    return { ok: true, added };
  };

  const handleAddSections = () => {
    const result = parseDraftSections(
      sectionDepartmentId,
      sectionNamesInput,
      pendingSections
    );
    if (!result.ok) {
      setSectionError(result.message);
      return;
    }
    setPendingSections((prev) => [...prev, ...result.added]);
    setSectionNamesInput("");
    setSectionError(null);
  };

  const handleRemoveSection = (departmentId: string, sectionName: string) => {
    setPendingSections((prev) =>
      prev.filter(
        (item) =>
          !(item.department_id === departmentId && item.name === sectionName)
      )
    );
  };

  const handleSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    const trimmedName = name.trim();
    if (trimmedName.length < 2 || trimmedName.length > 50) {
      setError("Academic year name must be between 2 and 50 characters.");
      return;
    }
    if (startDate && endDate && endDate < startDate) {
      setError("End date must be on or after the start date.");
      return;
    }

    let finalSections = pendingSections;
    if (!year && (sectionDepartmentId || sectionNamesInput.trim())) {
      const draftResult = parseDraftSections(
        sectionDepartmentId,
        sectionNamesInput,
        pendingSections
      );
      if (!draftResult.ok) {
        setSectionError(draftResult.message);
        return;
      }
      finalSections = [...pendingSections, ...draftResult.added];
      setPendingSections(finalSections);
      setSectionNamesInput("");
      setSectionError(null);
    }

    setError(null);
    onSubmit({
      name: trimmedName,
      start_date: startDate || null,
      end_date: endDate || null,
      is_active: isActive,
      ...(!year && finalSections.length > 0 ? { sections: finalSections } : {}),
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
        aria-labelledby="year-dialog-title"
        className="w-full max-w-xl rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="flex items-start justify-between border-b border-border px-6 py-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">
              Academic Structure
            </p>
            <h3 id="year-dialog-title" className="mt-1 text-lg font-semibold">
              {year ? "Edit academic year" : "Add academic year"}
            </h3>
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
            <Label htmlFor="year-name">Name</Label>
            <Input
              id="year-name"
              autoFocus
              maxLength={50}
              placeholder="e.g. 2025-26 or 1st Year"
              value={name}
              onChange={(event) => setName(event.target.value)}
              disabled={isSaving}
            />
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <Label htmlFor="year-start">
                Start date <span className="text-muted-foreground">(optional)</span>
              </Label>
              <Input
                id="year-start"
                type="date"
                value={startDate}
                onChange={(event) => setStartDate(event.target.value)}
                disabled={isSaving}
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="year-end">
                End date <span className="text-muted-foreground">(optional)</span>
              </Label>
              <Input
                id="year-end"
                type="date"
                value={endDate}
                onChange={(event) => setEndDate(event.target.value)}
                disabled={isSaving}
              />
            </div>
          </div>
          <div className="space-y-2">
            <Label htmlFor="year-status">Status</Label>
            <select
              id="year-status"
              className={SELECT_CLASS}
              value={isActive ? "active" : "inactive"}
              onChange={(event) => setIsActive(event.target.value === "active")}
              disabled={isSaving}
            >
              <option value="active">Active</option>
              <option value="inactive">Inactive</option>
            </select>
          </div>

          {!year && (
            <div className="space-y-3 rounded-xl border border-border bg-muted/30 p-4">
              <div className="flex items-center justify-between gap-2">
                <div>
                  <p className="text-sm font-medium text-foreground">
                    Sections{" "}
                    <span className="font-normal text-muted-foreground">
                      (optional)
                    </span>
                  </p>
                  <p className="text-xs text-muted-foreground">
                    Add one or more comma-separated sections per department.
                  </p>
                </div>
                {pendingSections.length > 0 && (
                  <Badge variant="outline">
                    {pendingSections.length} added
                  </Badge>
                )}
              </div>

              {departments.length === 0 ? (
                <p className="text-xs text-muted-foreground">
                  Create a department first to add sections along with this
                  academic year.
                </p>
              ) : (
                <>
                  <div className="grid gap-2 sm:grid-cols-[1fr_1fr_auto] sm:items-end">
                    <div className="space-y-1.5">
                      <Label htmlFor="year-section-dept" className="text-xs">
                        Department
                      </Label>
                      <select
                        id="year-section-dept"
                        className={SELECT_CLASS}
                        value={sectionDepartmentId}
                        onChange={(event) => {
                          setSectionDepartmentId(event.target.value);
                          if (sectionError) setSectionError(null);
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
                    </div>
                    <div className="space-y-1.5">
                      <Label htmlFor="year-section-names" className="text-xs">
                        Section name(s)
                      </Label>
                      <Input
                        id="year-section-names"
                        placeholder="e.g. A, B, C"
                        value={sectionNamesInput}
                        onChange={(event) => {
                          setSectionNamesInput(
                            event.target.value.toUpperCase()
                          );
                          if (sectionError) setSectionError(null);
                        }}
                        onKeyDown={(event) => {
                          if (event.key === "Enter") {
                            event.preventDefault();
                            handleAddSections();
                          }
                        }}
                        disabled={isSaving}
                      />
                    </div>
                    <Button
                      type="button"
                      variant="outline"
                      className="h-10"
                      onClick={handleAddSections}
                      disabled={isSaving}
                    >
                      <Plus className="h-4 w-4" />
                      <span>Add</span>
                    </Button>
                  </div>

                  {sectionError && (
                    <p role="alert" className="text-xs font-medium text-red-600">
                      {sectionError}
                    </p>
                  )}

                  {pendingSections.length > 0 && (
                    <div className="flex flex-wrap gap-2 pt-1">
                      {pendingSections.map((item) => {
                        const dept = deptById[item.department_id];
                        const deptLabel = dept ? dept.code : "DEPT";
                        return (
                          <span
                            key={`${item.department_id}::${item.name}`}
                            className="inline-flex items-center gap-1.5 rounded-full border border-border bg-background px-2.5 py-1 text-xs font-medium text-foreground"
                          >
                            <span>
                              {deptLabel} · {item.name}
                            </span>
                            <button
                              type="button"
                              aria-label={`Remove ${deptLabel} section ${item.name}`}
                              onClick={() =>
                                handleRemoveSection(
                                  item.department_id,
                                  item.name
                                )
                              }
                              disabled={isSaving}
                              className="rounded-full p-0.5 text-muted-foreground hover:bg-muted hover:text-foreground disabled:opacity-50"
                            >
                              <X className="h-3 w-3" />
                            </button>
                          </span>
                        );
                      })}
                    </div>
                  )}
                </>
              )}
            </div>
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
              {isSaving && <LoaderCircle className="h-4 w-4 animate-spin" />}
              <span>
                {isSaving
                  ? "Saving..."
                  : year
                    ? "Save changes"
                    : "Create academic year"}
              </span>
            </Button>
          </div>
        </form>
      </section>
    </div>
  );
}

function SectionFormDialog({
  section,
  departments,
  years,
  isSaving,
  onClose,
  onSubmit,
}: {
  section?: Section;
  departments: Department[];
  years: AcademicYear[];
  isSaving: boolean;
  onClose: () => void;
  onSubmit: (payload: SectionInput) => void;
}) {
  const [name, setName] = useState(section?.name ?? "");
  const [departmentId, setDepartmentId] = useState(section?.department_id ?? "");
  const [academicYearId, setAcademicYearId] = useState(
    section?.academic_year_id ?? ""
  );
  const [error, setError] = useState<string | null>(null);

  useEscapeToClose(!isSaving, onClose);

  const handleSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    const normalizedName = name.trim().toUpperCase();
    if (!normalizedName || normalizedName.length > 20) {
      setError("Section name must be between 1 and 20 characters.");
      return;
    }
    if (!departmentId) {
      setError("Select a department.");
      return;
    }
    if (!academicYearId) {
      setError("Select an academic year.");
      return;
    }
    setError(null);
    onSubmit({
      name: normalizedName,
      department_id: departmentId,
      academic_year_id: academicYearId,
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
        aria-labelledby="section-dialog-title"
        className="w-full max-w-lg rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="flex items-start justify-between border-b border-border px-6 py-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">
              Academic Structure
            </p>
            <h3 id="section-dialog-title" className="mt-1 text-lg font-semibold">
              {section ? "Edit section" : "Add section"}
            </h3>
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
            <Label htmlFor="section-name">Section name</Label>
            <Input
              id="section-name"
              autoFocus
              maxLength={20}
              placeholder="e.g. A, B, C"
              value={name}
              onChange={(event) => setName(event.target.value.toUpperCase())}
              disabled={isSaving}
            />
          </div>
          <div className="space-y-2">
            <Label htmlFor="section-department">Department</Label>
            <select
              id="section-department"
              className={SELECT_CLASS}
              value={departmentId}
              onChange={(event) => setDepartmentId(event.target.value)}
              disabled={isSaving}
            >
              <option value="">Select department</option>
              {departments.map((dept) => (
                <option key={dept.id} value={dept.id}>
                  {dept.name} ({dept.code})
                </option>
              ))}
            </select>
          </div>
          <div className="space-y-2">
            <Label htmlFor="section-year">Academic year</Label>
            <select
              id="section-year"
              className={SELECT_CLASS}
              value={academicYearId}
              onChange={(event) => setAcademicYearId(event.target.value)}
              disabled={isSaving}
            >
              <option value="">Select academic year</option>
              {years.map((year) => (
                <option key={year.id} value={year.id}>
                  {year.name}
                  {year.is_active ? "" : " (Inactive)"}
                </option>
              ))}
            </select>
          </div>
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
              {isSaving && <LoaderCircle className="h-4 w-4 animate-spin" />}
              <span>
                {isSaving
                  ? "Saving..."
                  : section
                    ? "Save changes"
                    : "Create section"}
              </span>
            </Button>
          </div>
        </form>
      </section>
    </div>
  );
}

function ConfirmActionDialog({
  title,
  description,
  confirmLabel,
  destructive,
  isPending,
  onClose,
  onConfirm,
}: {
  title: string;
  description: string;
  confirmLabel: string;
  destructive?: boolean;
  isPending: boolean;
  onClose: () => void;
  onConfirm: () => void;
}) {
  useEscapeToClose(!isPending, onClose);

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4 backdrop-blur-sm"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !isPending) onClose();
      }}
    >
      <section
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="confirm-action-title"
        aria-describedby="confirm-action-description"
        className="w-full max-w-md rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="p-6">
          <div
            className={`mb-4 flex h-11 w-11 items-center justify-center rounded-full ${
              destructive
                ? "bg-red-50 text-red-600"
                : "bg-emerald-50 text-emerald-600"
            }`}
          >
            {destructive ? (
              <AlertTriangle className="h-5 w-5" aria-hidden="true" />
            ) : (
              <CheckCircle2 className="h-5 w-5" aria-hidden="true" />
            )}
          </div>
          <h3 id="confirm-action-title" className="text-lg font-semibold">
            {title}
          </h3>
          <p
            id="confirm-action-description"
            className="mt-2 text-sm leading-6 text-muted-foreground"
          >
            {description}
          </p>
        </div>
        <div className="flex flex-col-reverse gap-2 border-t border-border bg-muted/30 px-6 py-4 sm:flex-row sm:justify-end">
          <Button
            type="button"
            variant="outline"
            onClick={onClose}
            disabled={isPending}
          >
            Cancel
          </Button>
          <Button
            type="button"
            variant={destructive ? "destructive" : "default"}
            onClick={onConfirm}
            disabled={isPending}
          >
            {isPending && <LoaderCircle className="h-4 w-4 animate-spin" />}
            <span>{isPending ? "Working..." : confirmLabel}</span>
          </Button>
        </div>
      </section>
    </div>
  );
}
