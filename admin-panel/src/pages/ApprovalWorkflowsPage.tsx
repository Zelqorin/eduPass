import { useEffect, useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  AlertTriangle,
  ArrowDown,
  ArrowRight,
  ArrowUp,
  CheckCircle2,
  Clock,
  Eye,
  GitBranch,
  LoaderCircle,
  RefreshCw,
  Save,
  Search,
  Settings2,
  ShieldCheck,
  TicketCheck,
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
import { Skeleton } from "@/components/ui/skeleton";
import { endpoints } from "@/lib/endpoints";
import type { PermissionType, PermissionWorkflowStep } from "@/types/api";

type ApproverRole = PermissionWorkflowStep["approver_role"];

type DialogState =
  | { kind: "view"; category: PermissionType }
  | { kind: "configure"; category: PermissionType }
  | null;

const ROLE_META: Record<
  ApproverRole,
  { label: string; description: string; badgeClass: string; required: boolean }
> = {
  faculty: {
    label: "Faculty",
    description: "Assigned section faculty member reviews the request first.",
    badgeClass: "bg-sky-50 text-sky-700 border-sky-200",
    required: true,
  },
  hod: {
    label: "HOD",
    description: "Head of Department validates department-level approval.",
    badgeClass: "bg-indigo-50 text-indigo-700 border-indigo-200",
    required: true,
  },
  principal: {
    label: "Principal",
    description: "Optional final institutional sign-off before pass issuance.",
    badgeClass: "bg-purple-50 text-purple-700 border-purple-200",
    required: false,
  },
};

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

function getSortedRoles(category: PermissionType): ApproverRole[] {
  const steps = [...(category.workflow_steps ?? [])].sort(
    (a, b) => a.step_order - b.step_order
  );
  if (steps.length === 0) return ["faculty", "hod"];
  return steps.map((step) => step.approver_role);
}

function validateStageOrder(roles: ApproverRole[]): string | null {
  if (roles.length < 2 || roles.length > 3) {
    return "Workflow must contain 2 or 3 approval stages.";
  }
  if (new Set(roles).size !== roles.length) {
    return "Duplicate approver roles are not allowed.";
  }
  if (!roles.includes("faculty") || !roles.includes("hod")) {
    return "Faculty and HOD approval stages are mandatory.";
  }
  if (roles[0] !== "faculty" || roles[1] !== "hod") {
    return "Stage order must start with Faculty (1) → HOD (2), followed optionally by Principal (3).";
  }
  if (roles.length === 3 && roles[2] !== "principal") {
    return "Principal must be the final approval stage before Digital Pass issuance.";
  }
  return null;
}

function WorkflowPipeline({ roles }: { roles: ApproverRole[] }) {
  return (
    <div className="flex flex-wrap items-center gap-2">
      {roles.map((role, index) => (
        <div key={`${role}-${index}`} className="flex items-center gap-2">
          <Badge
            variant="outline"
            className={`px-2.5 py-1 text-xs font-medium ${ROLE_META[role].badgeClass}`}
          >
            {index + 1}. {ROLE_META[role].label}
          </Badge>
          <ArrowRight
            className="h-3.5 w-3.5 shrink-0 text-muted-foreground"
            aria-hidden="true"
          />
        </div>
      ))}
      <Badge
        variant="outline"
        className="border-emerald-200 bg-emerald-50 px-2.5 py-1 text-xs font-medium text-emerald-700"
      >
        <TicketCheck className="mr-1 h-3 w-3" aria-hidden="true" />
        Digital Pass
      </Badge>
    </div>
  );
}

export function ApprovalWorkflowsPage() {
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [dialog, setDialog] = useState<DialogState>(null);

  const query = useQuery({
    queryKey: ["permission-types"],
    queryFn: endpoints.workflow.permissionTypes,
  });

  const saveWorkflow = useMutation({
    mutationFn: ({
      permissionTypeId,
      roles,
    }: {
      permissionTypeId: string;
      roles: ApproverRole[];
    }) =>
      endpoints.workflow.updateWorkflow(
        permissionTypeId,
        roles.map((approver_role, index) => ({
          step_order: index + 1,
          approver_role,
        }))
      ),
    onSuccess: async (result) => {
      toast.success(result.message);
      setDialog(null);
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ["permission-types"] }),
        queryClient.invalidateQueries({ queryKey: ["workflow-detail"] }),
        queryClient.invalidateQueries({ queryKey: ["dashboard", "admin"] }),
      ]);
    },
    onError: (error) => toast.error(error.message),
  });

  const categories = query.data ?? [];
  const threeStageCount = categories.filter(
    (c) => getSortedRoles(c).length === 3
  ).length;
  const twoStageCount = categories.length - threeStageCount;
  const totalPending = categories.reduce(
    (sum, c) => sum + (c.pending_request_count ?? 0),
    0
  );

  const visibleCategories = useMemo(() => {
    const normalized = search.trim().toLocaleLowerCase();
    if (!normalized) return categories;
    return categories.filter((c) => {
      const stages = getSortedRoles(c).join(" ");
      return `${c.name} ${c.code} ${stages}`
        .toLocaleLowerCase()
        .includes(normalized);
    });
  }, [categories, search]);

  const hideMetric = query.isLoading || (query.isError && !query.data);

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="System"
        title="Approval Workflows"
        description="View and configure approval stages for each permission category before Digital Pass issuance."
        actions={
          <Button
            type="button"
            variant="outline"
            size="sm"
            onClick={() => void query.refetch()}
            disabled={query.isFetching}
          >
            <RefreshCw
              className={`h-3.5 w-3.5 ${query.isFetching ? "animate-spin" : ""}`}
            />
            <span>Refresh</span>
          </Button>
        }
      />

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <MetricCard
          label="Permission categories"
          value={hideMetric ? "—" : categories.length}
          icon={GitBranch}
        />
        <MetricCard
          label="2-stage workflows"
          value={hideMetric ? "—" : twoStageCount}
          icon={CheckCircle2}
          accentClass="bg-sky-50 text-sky-700"
          hint="Faculty → HOD"
        />
        <MetricCard
          label="3-stage workflows"
          value={hideMetric ? "—" : threeStageCount}
          icon={ShieldCheck}
          accentClass="bg-purple-50 text-purple-700"
          hint="Faculty → HOD → Principal"
        />
        <MetricCard
          label="Pending requests"
          value={hideMetric ? "—" : totalPending}
          icon={Clock}
          accentClass="bg-amber-50 text-amber-700"
        />
      </div>

      <Card>
        <CardHeader className="gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div className="space-y-1.5">
            <CardTitle>Configured approval pipelines</CardTitle>
            <CardDescription>
              Faculty and HOD stages are mandatory; Principal approval can be
              enabled per category.
            </CardDescription>
          </div>
          <div className="relative w-full sm:w-64">
            <Search
              className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground"
              aria-hidden="true"
            />
            <Input
              aria-label="Search workflows"
              placeholder="Search category or stage..."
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
        </CardHeader>

        <CardContent>
          {query.isLoading && (
            <div
              className="space-y-3"
              role="status"
              aria-busy="true"
              aria-label="Loading approval workflows"
            >
              {Array.from({ length: 4 }).map((_, i) => (
                <Skeleton key={i} className="h-20 w-full rounded-xl" />
              ))}
            </div>
          )}

          {query.isError && !query.data && (
            <ErrorState
              title="Approval workflows could not be loaded"
              message={
                query.error instanceof Error
                  ? query.error.message
                  : "Could not load permission category workflows."
              }
              onRetry={() => void query.refetch()}
            />
          )}

          {!query.isLoading && query.data && visibleCategories.length === 0 && (
            <EmptyState
              title={
                categories.length === 0
                  ? "No permission categories configured"
                  : "No matching workflows"
              }
              description={
                categories.length === 0
                  ? "Create permission categories first to configure their approval stages."
                  : "Try another search query."
              }
            />
          )}

          {!query.isLoading && visibleCategories.length > 0 && (
            <div className="space-y-3">
              {visibleCategories.map((category) => {
                const roles = getSortedRoles(category);
                return (
                  <div
                    key={category.id}
                    className="flex flex-col gap-4 rounded-xl border border-border bg-card p-4 transition-colors hover:bg-muted/20 lg:flex-row lg:items-center lg:justify-between"
                  >
                    <div className="space-y-2.5">
                      <div className="flex flex-wrap items-center gap-2">
                        <h3 className="font-semibold text-foreground">
                          {category.name}
                        </h3>
                        <Badge variant="outline" className="font-mono text-xs">
                          {category.code}
                        </Badge>
                        <Badge
                          className={
                            category.is_active
                              ? "bg-emerald-50 text-emerald-700 hover:bg-emerald-50"
                              : "bg-red-50 text-red-700 hover:bg-red-50"
                          }
                        >
                          {category.is_active ? "Active" : "Inactive"}
                        </Badge>
                        {(category.pending_request_count ?? 0) > 0 && (
                          <Badge className="bg-amber-50 text-amber-700 hover:bg-amber-50">
                            {category.pending_request_count} pending
                          </Badge>
                        )}
                      </div>
                      <WorkflowPipeline roles={roles} />
                    </div>

                    <div className="flex shrink-0 items-center gap-2">
                      <Button
                        type="button"
                        variant="outline"
                        size="sm"
                        onClick={() => setDialog({ kind: "view", category })}
                      >
                        <Eye className="h-4 w-4" />
                        <span>View</span>
                      </Button>
                      <Button
                        type="button"
                        size="sm"
                        onClick={() =>
                          setDialog({ kind: "configure", category })
                        }
                      >
                        <Settings2 className="h-4 w-4" />
                        <span>Configure</span>
                      </Button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </CardContent>
      </Card>

      {dialog?.kind === "view" && (
        <ViewWorkflowDialog
          key={`view-${dialog.category.id}`}
          category={dialog.category}
          onClose={() => setDialog(null)}
          onConfigure={() =>
            setDialog({ kind: "configure", category: dialog.category })
          }
        />
      )}

      {dialog?.kind === "configure" && (
        <ConfigureWorkflowDialog
          key={`cfg-${dialog.category.id}`}
          category={dialog.category}
          isSaving={saveWorkflow.isPending}
          onClose={() => setDialog(null)}
          onSave={(roles) =>
            saveWorkflow.mutate({
              permissionTypeId: dialog.category.id,
              roles,
            })
          }
        />
      )}
    </div>
  );
}

function ViewWorkflowDialog({
  category,
  onClose,
  onConfigure,
}: {
  category: PermissionType;
  onClose: () => void;
  onConfigure: () => void;
}) {
  useEscapeToClose(true, onClose);
  const detailQuery = useQuery({
    queryKey: ["workflow-detail", category.id],
    queryFn: () => endpoints.workflow.getWorkflow(category.id),
  });

  const detail = detailQuery.data;
  const roles = detail ? getSortedRoles(detail) : getSortedRoles(category);
  const pendingByStage = detail?.pending_by_stage ?? {};

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center overflow-y-auto bg-slate-950/50 p-4 backdrop-blur-sm"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
    >
      <section
        role="dialog"
        aria-modal="true"
        aria-labelledby="view-workflow-title"
        className="w-full max-w-xl rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="flex items-start justify-between border-b border-border px-6 py-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">
              {category.code}
            </p>
            <h3 id="view-workflow-title" className="mt-1 text-lg font-semibold">
              {category.name} — Approval workflow
            </h3>
            {category.description && (
              <p className="mt-1 text-sm text-muted-foreground">
                {category.description}
              </p>
            )}
          </div>
          <Button
            type="button"
            variant="ghost"
            size="icon"
            aria-label="Close dialog"
            onClick={onClose}
          >
            <X className="h-4 w-4" />
          </Button>
        </div>

        <div className="space-y-5 px-6 py-5">
          <div>
            <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
              Approval flow
            </p>
            <WorkflowPipeline roles={roles} />
          </div>

          <div className="space-y-2.5">
            <p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
              Stage details
            </p>
            {detailQuery.isLoading ? (
              <Skeleton className="h-24 w-full rounded-lg" />
            ) : (
              <ol className="space-y-2">
                {roles.map((role, index) => {
                  const stageCount = pendingByStage[String(index + 1)] ?? 0;
                  return (
                    <li
                      key={role}
                      className="flex items-center justify-between gap-3 rounded-lg border border-border bg-muted/20 p-3"
                    >
                      <div>
                        <p className="text-sm font-medium text-foreground">
                          Stage {index + 1}: {ROLE_META[role].label}
                        </p>
                        <p className="text-xs text-muted-foreground">
                          {ROLE_META[role].description}
                        </p>
                      </div>
                      <Badge variant="outline">
                        {stageCount} pending
                      </Badge>
                    </li>
                  );
                })}
                <li className="flex items-center justify-between gap-3 rounded-lg border border-emerald-200 bg-emerald-50/60 p-3">
                  <div>
                    <p className="text-sm font-medium text-emerald-900">
                      Final Output: Digital Pass Issued
                    </p>
                    <p className="text-xs text-emerald-800">
                      Pass becomes available with a secure QR code once all
                      stages approve.
                    </p>
                  </div>
                  <TicketCheck
                    className="h-4 w-4 shrink-0 text-emerald-700"
                    aria-hidden="true"
                  />
                </li>
              </ol>
            )}
          </div>

          <div className="flex flex-col-reverse gap-2 border-t border-border pt-4 sm:flex-row sm:justify-end">
            <Button type="button" variant="outline" onClick={onClose}>
              Close
            </Button>
            <Button type="button" onClick={onConfigure}>
              <Settings2 className="h-4 w-4" />
              <span>Configure workflow</span>
            </Button>
          </div>
        </div>
      </section>
    </div>
  );
}

function ConfigureWorkflowDialog({
  category,
  isSaving,
  onClose,
  onSave,
}: {
  category: PermissionType;
  isSaving: boolean;
  onClose: () => void;
  onSave: (roles: ApproverRole[]) => void;
}) {
  const initialRoles = useMemo(() => getSortedRoles(category), [category]);
  const [roles, setRoles] = useState<ApproverRole[]>(initialRoles);
  useEscapeToClose(!isSaving, onClose);

  const detailQuery = useQuery({
    queryKey: ["workflow-detail", category.id],
    queryFn: () => endpoints.workflow.getWorkflow(category.id),
  });

  const stage3Pending = detailQuery.data?.pending_by_stage?.["3"] ?? 0;
  const principalEnabled = roles.includes("principal");
  const validationError = validateStageOrder(roles);
  const removedPrincipalWithPending =
    !principalEnabled && stage3Pending > 0;
  const hasChanged =
    roles.length !== initialRoles.length ||
    roles.some((role, idx) => role !== initialRoles[idx]);

  const togglePrincipal = () => {
    setRoles((current) =>
      current.includes("principal")
        ? current.filter((role) => role !== "principal")
        : [...current, "principal"]
    );
  };

  const moveStage = (index: number, direction: -1 | 1) => {
    const target = index + direction;
    if (target < 0 || target >= roles.length) return;
    setRoles((current) => {
      const next = [...current];
      const temp = next[index];
      next[index] = next[target];
      next[target] = temp;
      return next;
    });
  };

  const canSave =
    !isSaving &&
    hasChanged &&
    !validationError &&
    !removedPrincipalWithPending;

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
        aria-labelledby="configure-workflow-title"
        className="my-auto w-full max-w-xl rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="flex items-start justify-between border-b border-border px-6 py-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">
              {category.code}
            </p>
            <h3
              id="configure-workflow-title"
              className="mt-1 text-lg font-semibold"
            >
              Configure workflow — {category.name}
            </h3>
            <p className="mt-1 text-sm text-muted-foreground">
              Choose approver roles and verify stage order before saving.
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

        <div className="space-y-5 px-6 py-5">
          <div className="space-y-2">
            <p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
              Approver roles
            </p>
            <div className="grid gap-2 sm:grid-cols-3">
              {(["faculty", "hod", "principal"] as const).map((role) => {
                const enabled = roles.includes(role);
                const mandatory = ROLE_META[role].required;
                return (
                  <label
                    key={role}
                    className={`flex cursor-pointer items-center gap-2 rounded-lg border p-3 text-sm ${
                      enabled
                        ? "border-primary/40 bg-primary/5"
                        : "border-border bg-card"
                    } ${mandatory ? "cursor-not-allowed opacity-90" : ""}`}
                  >
                    <input
                      type="checkbox"
                      checked={enabled}
                      disabled={mandatory || isSaving}
                      onChange={togglePrincipal}
                      className="h-4 w-4 rounded border-input accent-primary"
                    />
                    <div>
                      <p className="font-medium">{ROLE_META[role].label}</p>
                      <p className="text-[11px] text-muted-foreground">
                        {mandatory ? "Required" : "Optional"}
                      </p>
                    </div>
                  </label>
                );
              })}
            </div>
          </div>

          <div className="space-y-2">
            <p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
              Stage order
            </p>
            <ol className="space-y-2">
              {roles.map((role, index) => (
                <li
                  key={role}
                  className="flex items-center justify-between gap-3 rounded-lg border border-border bg-muted/20 p-3"
                >
                  <div className="flex items-center gap-3">
                    <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-primary/10 text-xs font-bold text-primary">
                      {index + 1}
                    </span>
                    <div>
                      <p className="text-sm font-medium">
                        {ROLE_META[role].label}
                      </p>
                      <p className="text-xs text-muted-foreground">
                        {ROLE_META[role].description}
                      </p>
                    </div>
                  </div>
                  <div className="flex items-center gap-1">
                    <Button
                      type="button"
                      variant="ghost"
                      size="icon"
                      aria-label={`Move ${ROLE_META[role].label} up`}
                      disabled={index === 0 || isSaving}
                      onClick={() => moveStage(index, -1)}
                    >
                      <ArrowUp className="h-4 w-4" />
                    </Button>
                    <Button
                      type="button"
                      variant="ghost"
                      size="icon"
                      aria-label={`Move ${ROLE_META[role].label} down`}
                      disabled={index === roles.length - 1 || isSaving}
                      onClick={() => moveStage(index, 1)}
                    >
                      <ArrowDown className="h-4 w-4" />
                    </Button>
                  </div>
                </li>
              ))}
            </ol>
          </div>

          <div className="space-y-2">
            <p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
              Preview pipeline
            </p>
            <WorkflowPipeline roles={roles} />
          </div>

          {validationError && (
            <div
              role="alert"
              className="flex items-start gap-2 rounded-lg border border-red-200 bg-red-50 px-3 py-2.5 text-xs text-red-800"
            >
              <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
              <span>{validationError}</span>
            </div>
          )}

          {removedPrincipalWithPending && (
            <div
              role="alert"
              className="flex items-start gap-2 rounded-lg border border-red-200 bg-red-50 px-3 py-2.5 text-xs text-red-800"
            >
              <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
              <span>
                {stage3Pending} pending request
                {stage3Pending === 1 ? " is" : "s are"} currently awaiting
                Principal approval. Resolve them before removing the Principal
                stage.
              </span>
            </div>
          )}

          {!validationError &&
            !removedPrincipalWithPending &&
            (category.pending_request_count ?? 0) > 0 &&
            hasChanged && (
              <div className="flex items-start gap-2 rounded-lg border border-amber-200 bg-amber-50 px-3 py-2.5 text-xs text-amber-800">
                <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
                <span>
                  {category.pending_request_count} pending request
                  {category.pending_request_count === 1 ? "" : "s"} currently
                  exist for this category. Changes apply immediately to workflow
                  progression.
                </span>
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
              type="button"
              disabled={!canSave}
              onClick={() => onSave(roles)}
            >
              {isSaving ? (
                <LoaderCircle className="h-4 w-4 animate-spin" />
              ) : (
                <Save className="h-4 w-4" />
              )}
              <span>{isSaving ? "Saving..." : "Save configuration"}</span>
            </Button>
          </div>
        </div>
      </section>
    </div>
  );
}
