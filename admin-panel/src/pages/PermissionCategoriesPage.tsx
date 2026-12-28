import { useEffect, useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  AlertTriangle,
  CheckCircle2,
  FileCheck2,
  LoaderCircle,
  Pencil,
  Plus,
  Power,
  RefreshCw,
  Search,
  Tags,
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
import type { PermissionType, PermissionTypeInput } from "@/types/api";

type DialogState =
  | { kind: "create" }
  | { kind: "edit"; category: PermissionType }
  | { kind: "toggle-status"; category: PermissionType }
  | null;

type StatusFilter = "all" | "active" | "inactive";

const CODE_PATTERN = /^[A-Za-z0-9._-]+$/;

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

export function PermissionCategoriesPage() {
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState<StatusFilter>("all");
  const [dialog, setDialog] = useState<DialogState>(null);

  const query = useQuery({
    queryKey: ["permission-types"],
    queryFn: endpoints.workflow.permissionTypes,
  });

  const invalidateRelated = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ["permission-types"] }),
      queryClient.invalidateQueries({ queryKey: ["dashboard", "admin"] }),
    ]);
  };

  const createCategory = useMutation({
    mutationFn: endpoints.workflow.createPermissionType,
    onSuccess: async () => {
      toast.success("Permission category created with default Faculty → HOD workflow.");
      setDialog(null);
      await invalidateRelated();
    },
    onError: (error) => toast.error(error.message),
  });

  const updateCategory = useMutation({
    mutationFn: ({
      id,
      payload,
    }: {
      id: string;
      payload: PermissionTypeInput;
    }) => endpoints.workflow.updatePermissionType(id, payload),
    onSuccess: async () => {
      toast.success("Permission category updated successfully.");
      setDialog(null);
      await invalidateRelated();
    },
    onError: (error) => toast.error(error.message),
  });

  const toggleStatus = useMutation({
    mutationFn: ({ id, is_active }: { id: string; is_active: boolean }) =>
      endpoints.workflow.setPermissionTypeStatus(id, is_active),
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

  const categories = query.data ?? [];
  const activeCount = categories.filter((c) => c.is_active).length;
  const docRequiredCount = categories.filter((c) => c.requires_document).length;

  const visibleCategories = useMemo(() => {
    const normalized = search.trim().toLocaleLowerCase();
    return categories.filter((category) => {
      if (statusFilter === "active" && !category.is_active) return false;
      if (statusFilter === "inactive" && category.is_active) return false;
      if (!normalized) return true;
      return `${category.code} ${category.name} ${category.description ?? ""}`
        .toLocaleLowerCase()
        .includes(normalized);
    });
  }, [categories, statusFilter, search]);

  const hasFilters = Boolean(search.trim()) || statusFilter !== "all";
  const hideMetric = query.isLoading || (query.isError && !query.data);

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="System"
        title="Permission Categories"
        description="Create, edit, configure document requirements, and activate or deactivate permission categories."
        actions={
          <>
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
            <Button
              type="button"
              size="sm"
              onClick={() => setDialog({ kind: "create" })}
            >
              <Plus className="h-4 w-4" />
              <span>Add category</span>
            </Button>
          </>
        }
      />

      <div className="grid gap-4 sm:grid-cols-3">
        <MetricCard
          label="Total categories"
          value={hideMetric ? "—" : categories.length}
          icon={Tags}
        />
        <MetricCard
          label="Active categories"
          value={hideMetric ? "—" : activeCount}
          icon={CheckCircle2}
          accentClass="bg-emerald-50 text-emerald-700"
        />
        <MetricCard
          label="Document required"
          value={hideMetric ? "—" : docRequiredCount}
          icon={FileCheck2}
          accentClass="bg-amber-50 text-amber-700"
        />
      </div>

      <Card>
        <CardHeader className="gap-4 lg:flex-row lg:items-center lg:justify-between">
          <div className="space-y-1.5">
            <CardTitle>Category directory</CardTitle>
            <CardDescription>
              Configure permission types and whether supporting documents are
              required.
            </CardDescription>
          </div>
          <div className="flex flex-col gap-2 sm:flex-row sm:items-center">
            <div
              role="group"
              aria-label="Filter by category status"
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
            <div className="relative w-full sm:w-60">
              <Search
                className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground"
                aria-hidden="true"
              />
              <Input
                aria-label="Search permission categories"
                placeholder="Search code or name..."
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
          {query.isLoading && (
            <div
              className="space-y-3"
              role="status"
              aria-busy="true"
              aria-label="Loading permission categories"
            >
              {Array.from({ length: 4 }).map((_, i) => (
                <Skeleton key={i} className="h-14 w-full rounded-lg" />
              ))}
            </div>
          )}

          {query.isError && !query.data && (
            <ErrorState
              title="Unable to load permission categories"
              message={
                query.error instanceof Error
                  ? query.error.message
                  : "An unexpected error occurred while loading permission categories."
              }
              onRetry={() => void query.refetch()}
            />
          )}

          {!query.isLoading &&
            query.data &&
            visibleCategories.length === 0 && (
              <div className="space-y-3">
                <EmptyState
                  title={
                    categories.length === 0
                      ? "No permission categories yet"
                      : "No matching categories"
                  }
                  description={
                    categories.length === 0
                      ? "Create your first permission category to enable student requests."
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

          {!query.isLoading && visibleCategories.length > 0 && (
            <div className="overflow-x-auto">
              <table className="w-full min-w-[820px] text-left text-sm">
                <thead>
                  <tr className="border-b border-border text-xs uppercase tracking-wide text-muted-foreground">
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Category code
                    </th>
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Category name
                    </th>
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Description
                    </th>
                    <th scope="col" className="px-3 py-3 font-semibold">
                      Document requirement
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
                  {visibleCategories.map((category) => (
                    <tr
                      key={category.id}
                      className="transition-colors hover:bg-muted/40"
                    >
                      <td className="px-3 py-4">
                        <Badge variant="outline" className="font-mono text-xs">
                          {category.code}
                        </Badge>
                      </td>
                      <td className="px-3 py-4">
                        <p className="font-medium text-foreground">
                          {category.name}
                        </p>
                        {(category.pending_request_count ?? 0) > 0 && (
                          <p className="text-xs text-amber-700">
                            {category.pending_request_count} pending request
                            {category.pending_request_count === 1 ? "" : "s"}
                          </p>
                        )}
                      </td>
                      <td className="max-w-xs px-3 py-4 text-muted-foreground">
                        <p className="line-clamp-2">
                          {category.description || "—"}
                        </p>
                      </td>
                      <td className="px-3 py-4">
                        <Badge
                          className={
                            category.requires_document
                              ? "bg-amber-50 text-amber-700 hover:bg-amber-50"
                              : "bg-slate-100 text-slate-700 hover:bg-slate-100"
                          }
                        >
                          {category.requires_document ? "Required" : "Optional"}
                        </Badge>
                      </td>
                      <td className="px-3 py-4">
                        <Badge
                          className={
                            category.is_active
                              ? "bg-emerald-50 text-emerald-700 hover:bg-emerald-50"
                              : "bg-red-50 text-red-700 hover:bg-red-50"
                          }
                        >
                          {category.is_active ? "Active" : "Inactive"}
                        </Badge>
                      </td>
                      <td className="px-3 py-4">
                        <div className="flex justify-end gap-1">
                          <Button
                            type="button"
                            variant="ghost"
                            size="icon"
                            aria-label={`Edit ${category.name}`}
                            title="Edit category"
                            onClick={() =>
                              setDialog({ kind: "edit", category })
                            }
                          >
                            <Pencil className="h-4 w-4" />
                          </Button>
                          <Button
                            type="button"
                            variant="ghost"
                            size="icon"
                            className={
                              category.is_active
                                ? "text-amber-600 hover:bg-amber-50 hover:text-amber-700"
                                : "text-emerald-600 hover:bg-emerald-50 hover:text-emerald-700"
                            }
                            aria-label={
                              category.is_active
                                ? `Deactivate ${category.name}`
                                : `Activate ${category.name}`
                            }
                            title={
                              category.is_active
                                ? "Deactivate category"
                                : "Activate category"
                            }
                            onClick={() =>
                              setDialog({ kind: "toggle-status", category })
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
                Showing {visibleCategories.length} of {categories.length}{" "}
                categories
              </p>
            </div>
          )}
        </CardContent>
      </Card>

      {(dialog?.kind === "create" || dialog?.kind === "edit") && (
        <CategoryFormDialog
          key={dialog.kind === "edit" ? dialog.category.id : "new-category"}
          category={dialog.kind === "edit" ? dialog.category : undefined}
          isSaving={createCategory.isPending || updateCategory.isPending}
          onClose={() => setDialog(null)}
          onSubmit={(payload) => {
            if (dialog.kind === "create") {
              createCategory.mutate(payload);
            } else {
              updateCategory.mutate({ id: dialog.category.id, payload });
            }
          }}
        />
      )}

      {dialog?.kind === "toggle-status" && (
        <ToggleCategoryStatusDialog
          category={dialog.category}
          isSaving={toggleStatus.isPending}
          onClose={() => setDialog(null)}
          onConfirm={() =>
            toggleStatus.mutate({
              id: dialog.category.id,
              is_active: !dialog.category.is_active,
            })
          }
        />
      )}
    </div>
  );
}

function CategoryFormDialog({
  category,
  isSaving,
  onClose,
  onSubmit,
}: {
  category?: PermissionType;
  isSaving: boolean;
  onClose: () => void;
  onSubmit: (payload: PermissionTypeInput) => void;
}) {
  const [code, setCode] = useState(category?.code ?? "");
  const [name, setName] = useState(category?.name ?? "");
  const [description, setDescription] = useState(category?.description ?? "");
  const [requiresDocument, setRequiresDocument] = useState(
    category?.requires_document ?? false
  );
  const [isActive, setIsActive] = useState(category?.is_active ?? true);
  const [errors, setErrors] = useState<Record<string, string>>({});

  useEscapeToClose(!isSaving, onClose);

  const handleSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    const normalizedCode = code.trim().toUpperCase().replace(/\s+/g, "_");
    const normalizedName = name.trim();
    const nextErrors: Record<string, string> = {};

    if (normalizedCode.length < 2 || normalizedCode.length > 50) {
      nextErrors.code = "Category code must be 2–50 characters.";
    } else if (!CODE_PATTERN.test(normalizedCode)) {
      nextErrors.code =
        "Use only letters, numbers, dots, underscores, or hyphens.";
    }
    if (normalizedName.length < 2 || normalizedName.length > 100) {
      nextErrors.name = "Category name must be 2–100 characters.";
    }
    if (description.trim().length > 500) {
      nextErrors.description = "Description cannot exceed 500 characters.";
    }

    setErrors(nextErrors);
    if (Object.keys(nextErrors).length > 0) return;

    onSubmit({
      code: normalizedCode,
      name: normalizedName,
      description: description.trim() || null,
      requires_document: requiresDocument,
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
        aria-labelledby="category-dialog-title"
        className="w-full max-w-lg rounded-2xl border border-border bg-card shadow-2xl"
      >
        <div className="flex items-start justify-between border-b border-border px-6 py-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-primary">
              System
            </p>
            <h3 id="category-dialog-title" className="mt-1 text-lg font-semibold">
              {category ? "Edit permission category" : "Add permission category"}
            </h3>
            {!category && (
              <p className="mt-1 text-sm text-muted-foreground">
                New categories start with a default Faculty → HOD approval
                workflow (editable in Approval Workflows).
              </p>
            )}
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
              <Label htmlFor="category-code">Category code</Label>
              <Input
                id="category-code"
                autoFocus
                maxLength={50}
                placeholder="e.g. INTERNSHIP"
                value={code}
                onChange={(event) =>
                  setCode(event.target.value.toUpperCase().replace(/\s+/g, "_"))
                }
                disabled={isSaving}
              />
              {errors.code && (
                <p role="alert" className="text-xs font-medium text-red-600">
                  {errors.code}
                </p>
              )}
            </div>
            <div className="space-y-2">
              <Label htmlFor="category-status">Status</Label>
              <select
                id="category-status"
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

          <div className="space-y-2">
            <Label htmlFor="category-name">Category name</Label>
            <Input
              id="category-name"
              maxLength={100}
              placeholder="e.g. Internship Permission"
              value={name}
              onChange={(event) => setName(event.target.value)}
              disabled={isSaving}
            />
            {errors.name && (
              <p role="alert" className="text-xs font-medium text-red-600">
                {errors.name}
              </p>
            )}
          </div>

          <div className="space-y-2">
            <Label htmlFor="category-description">
              Description <span className="text-muted-foreground">(optional)</span>
            </Label>
            <textarea
              id="category-description"
              rows={3}
              maxLength={500}
              placeholder="Describe when students should use this permission category..."
              value={description}
              onChange={(event) => setDescription(event.target.value)}
              disabled={isSaving}
              className="flex w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring disabled:cursor-not-allowed disabled:opacity-50"
            />
            {errors.description && (
              <p role="alert" className="text-xs font-medium text-red-600">
                {errors.description}
              </p>
            )}
          </div>

          <label className="flex cursor-pointer items-start gap-3 rounded-lg border border-border bg-muted/30 p-3">
            <input
              type="checkbox"
              className="mt-0.5 h-4 w-4 rounded border-input accent-primary"
              checked={requiresDocument}
              onChange={(event) => setRequiresDocument(event.target.checked)}
              disabled={isSaving}
            />
            <div>
              <p className="text-sm font-medium text-foreground">
                Require supporting document
              </p>
              <p className="text-xs text-muted-foreground">
                Students must attach proof (e.g., offer letter or medical slip)
                when applying under this category.
              </p>
            </div>
          </label>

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
              ) : category ? (
                <Pencil className="h-4 w-4" />
              ) : (
                <Plus className="h-4 w-4" />
              )}
              <span>
                {isSaving
                  ? "Saving..."
                  : category
                    ? "Save changes"
                    : "Create category"}
              </span>
            </Button>
          </div>
        </form>
      </section>
    </div>
  );
}

function ToggleCategoryStatusDialog({
  category,
  isSaving,
  onClose,
  onConfirm,
}: {
  category: PermissionType;
  isSaving: boolean;
  onClose: () => void;
  onConfirm: () => void;
}) {
  const isCurrentlyActive = category.is_active;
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
        aria-labelledby="toggle-category-title"
        aria-describedby="toggle-category-description"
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
          <h3 id="toggle-category-title" className="text-lg font-semibold">
            {isCurrentlyActive ? "Deactivate" : "Activate"} {category.name}?
          </h3>
          <p
            id="toggle-category-description"
            className="mt-2 text-sm leading-6 text-muted-foreground"
          >
            {isCurrentlyActive
              ? "Deactivating prevents new requests from using this category while preserving existing requests and history."
              : "Reactivating makes this category available for new student permission requests again."}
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
                  ? "Deactivate category"
                  : "Activate category"}
            </span>
          </Button>
        </div>
      </section>
    </div>
  );
}
