import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Plus, RefreshCw, Search, Send, ChevronLeft, ChevronRight, X } from "lucide-react";
import { useAuth } from "@/context/AuthContext";
import {
  endpoints,
  NOTIFICATION_AUDIENCE_OPTIONS,
  type NotificationAudienceType,
  type NotificationCreateRequest,
  type NotificationCreateResponse,
} from "@/lib/endpoints";
import type { NotificationAudienceOption } from "@/types/api";
import {
  EmptyState,
  ErrorState,
  LoadingGrid,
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
import { Separator } from "@/components/ui/separator";

export function NotificationsPage() {
  const { webRole } = useAuth();
  if (!webRole) return null;

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Notification Management"
        title="Notifications"
        description={
          webRole === "admin"
            ? "Compose and send announcements to students, faculty, or specific groups."
            : "View notification history for your role scope."
        }
        actions={
          webRole === "admin" ? <ComposeButton /> : undefined
        }
      />

      {webRole === "admin" && <ComposeSection />}

      <Separator />

      <NotificationsList />
    </div>
  );
}

function ComposeButton() {
  const [open, setOpen] = useState(false);
  return (
    <div className="fixed bottom-6 right-6 z-50">
      <Button
        variant="default"
        size="sm"
        onClick={() => setOpen(true)}
        className="shadow-lg"
      >
        <Plus className="h-4 w-4 mr-2" />
        Compose Announcement
      </Button>
      {open && (
        <ComposeDialog open={open} onClose={() => setOpen(false)} />
      )}
    </div>
  );
}

function ComposeDialog({
  open,
  onClose,
}: {
  open: boolean;
  onClose: () => void;
}) {
  const [form, setForm] = useState<NotificationCreateRequest>({
    title: "",
    message: "",
    audience_type: "all_students",
    audience_value: null,
    idempotency_key: "",
  });
  const [audienceValue, setAudienceValue] = useState("");
  const [selectedAudience, setSelectedAudience] = useState<NotificationAudienceType>(
    "all_students"
  );
  const [submitting, setSubmitting] = useState(false);
  const [result, setResult] = useState<NotificationCreateResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [payloadHash, setPayloadHash] = useState<string | null>(null);

  const audienceOption = NOTIFICATION_AUDIENCE_OPTIONS.find(
    (o: NotificationAudienceOption) => o.value === selectedAudience
  );

  // Compute a stable hash of the current payload so we can detect changes.
  const computePayloadHash = () => {
    const payload = {
      title: form.title.trim(),
      message: form.message.trim(),
      audience_type: selectedAudience,
      audience_value:
        audienceOption?.requiresValue && audienceValue.trim()
          ? audienceValue.trim()
          : null,
    };
    return JSON.stringify(payload);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (submitting) return; // Prevent double-click submissions
    setSubmitting(true);
    setError(null);
    setResult(null);

    try {
      const currentHash = computePayloadHash();

      // Generate a new key when:
      // 1. There is no key yet (first submission), or
      // 2. The payload has changed since the last key was generated.
      // Reuse the same key when retrying an unchanged submission.
      if (!form.idempotency_key || payloadHash !== currentHash) {
        setForm({
          ...form,
          idempotency_key: `${crypto.randomUUID()}-${Date.now()}`,
        });
        setPayloadHash(currentHash);
      }

      const response = await endpoints.notifications.create({
        title: form.title.trim(),
        message: form.message.trim(),
        audience_type: selectedAudience,
        audience_value:
          audienceOption?.requiresValue && audienceValue.trim()
            ? audienceValue.trim()
            : null,
        idempotency_key: form.idempotency_key,
      });
      setResult({
        id: response.id,
        sent: response.sent,
        failed: response.failed,
        skipped: response.skipped,
        reason: response.reason,
        recipient_count: response.recipient_count,
        device_count: response.device_count,
      });
      // After successful submission, reset the form and key so a new
      // submission generates a fresh key.
      setForm({
        title: "",
        message: "",
        audience_type: "all_students",
        audience_value: null,
        idempotency_key: "",
      });
      setPayloadHash(null);
      setAudienceValue("");
      setSelectedAudience("all_students");
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to send notification."
      );
    } finally {
      setSubmitting(false);
    }
  };

  if (!open) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center">
      <div
        className="fixed inset-0 bg-slate-900/40 backdrop-blur-sm"
        onClick={onClose}
      />
      <div className="relative w-full max-w-2xl m-4 bg-card border border-border rounded-xl shadow-xl">
        <div className="flex items-center justify-between p-6 border-b border-border">
          <h2 className="text-lg font-bold text-foreground">
            Compose Announcement
          </h2>
          <Button
            variant="outline"
            size="sm"
            onClick={onClose}
            className="hover:bg-muted"
          >
            <X className="h-4 w-4" />
          </Button>
        </div>
        <form onSubmit={handleSubmit} className="p-6 space-y-5">
          <div className="grid gap-4 md:grid-cols-2">
            <div className="space-y-2">
              <Label>Title</Label>
              <Input
                value={form.title}
                onChange={(e) =>
                  setForm({ ...form, title: e.target.value })
                }
                placeholder="e.g. Campus closure tomorrow"
                required
              />
            </div>
            <div className="space-y-2">
              <Label>Target audience</Label>
              <select
                value={selectedAudience}
                onChange={(e) => {
                  setSelectedAudience(
                    e.target.value as NotificationAudienceType
                  );
                  setAudienceValue("");
                }}
                className="block w-full rounded-lg border border-input bg-input px-3 py-2 text-sm text-foreground"
              >
                {NOTIFICATION_AUDIENCE_OPTIONS.map((opt: NotificationAudienceOption) => (
                  <option key={opt.value} value={opt.value}>
                    {opt.label}
                  </option>
                ))}
              </select>
            </div>
          </div>

          {audienceOption?.requiresValue && (
            <div className="space-y-2">
              <Label>Audience value</Label>
              <Input
                value={audienceValue}
                onChange={(e) => setAudienceValue(e.target.value)}
                placeholder={audienceOption.valuePlaceholder}
                required
              />
              <p className="text-xs text-muted-foreground">
                Enter the {audienceOption.label.toLowerCase()} identifier.
              </p>
            </div>
          )}

          <div className="space-y-2">
            <Label>Message</Label>
            <textarea
              value={form.message}
              onChange={(e) =>
                setForm({ ...form, message: e.target.value })
              }
              placeholder="Your announcement text..."
              rows={4}
              className="block w-full rounded-lg border border-input bg-input px-3 py-2 text-sm text-foreground"
              required
            />
          </div>

          {error && (
            <div className="rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700">
              {error}
            </div>
          )}

          <div className="flex items-center justify-between pt-4 border-t border-border">
            <Button
              type="button"
              variant="outline"
              onClick={onClose}
              disabled={submitting}
            >
              Cancel
            </Button>
            <Button
              type="submit"
              variant="default"
              disabled={
                submitting ||
                !form.title.trim() ||
                !form.message.trim()
              }
              className="shadow-lg"
            >
              {submitting ? (
                <div className="flex items-center gap-2">
                  <RefreshCw className="h-4 w-4 animate-spin" />
                  <span>Sending…</span>
                </div>
              ) : (
                <div className="flex items-center gap-2">
                  <Send className="h-4 w-4" />
                  <span>Send Announcement</span>
                </div>
              )}
            </Button>
          </div>

          {result && (
            <div
              className={`rounded-lg p-4 mt-4 ${
                result.sent > 0
                  ? "border-emerald-200 bg-emerald-50"
                  : "border-amber-200 bg-amber-50"
              }`}
            >
              <div className="flex items-start gap-3">
                <div className="flex h-8 w-8 items-center justify-center rounded-full bg-emerald-100 text-emerald-600 shrink-0">
                  <Send className="h-4 w-4" />
                </div>
                <div className="space-y-1">
                  <p className="text-sm font-semibold text-emerald-800">
                    Announcement sent
                  </p>
                  <p className="text-xs text-emerald-700">
                    {result.recipient_count} recipient(s) ·{" "}
                    {result.device_count} device(s) · {result.sent} delivered ·
                    {result.failed} failed
                  </p>
                  {result.reason && (
                    <p className="text-xs text-emerald-700">
                      {result.reason}
                    </p>
                  )}
                </div>
              </div>
            </div>
          )}
        </form>
      </div>
    </div>
  );
}

function ComposeSection() {
  return (
    <div className="border-t border-border pt-6">
      <PageHeader
        eyebrow="Compose Announcement"
        title="Send a new notification"
        description="Create and send a push notification to a targeted audience."
      />
      <div className="mt-6 max-w-2xl">
        <ComposeButton />
      </div>
    </div>
  );
}

function NotificationsList() {
  const [page, setPage] = useState(1);
  const [search, setSearch] = useState("");
  const [pageSize, setPageSize] = useState(10);

  const query = useQuery({
    queryKey: ["notifications", "admin", page, pageSize, search],
    queryFn: () =>
      endpoints.notifications.list({ page, page_size: pageSize, search }),
  });

  const data = query.data ?? [];
  const totalPages = Math.ceil(data.length / pageSize) || 1;

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-col sm:flex-row sm:items-end sm:justify-between gap-3">
        <div className="flex items-center gap-2">
          <Search className="h-4 w-4 text-muted-foreground" />
          <Input
            value={search}
            onChange={(e) => {
              setSearch(e.target.value);
              setPage(1);
            }}
            placeholder="Search notifications by title…"
          />
        </div>
        <div className="flex items-center gap-2">
          <Label htmlFor="page-size">Per page</Label>
          <select
            id="page-size"
            value={pageSize}
            onChange={(e) => {
              setPageSize(Number(e.target.value));
              setPage(1);
            }}
            className="rounded-lg border border-input bg-input px-2 py-1 text-sm"
          >
            {[10, 20, 50].map((size: number) => (
              <option key={size} value={size}>
                {size}
              </option>
            ))}
          </select>
        </div>
      </div>

      {query.isLoading && <LoadingGrid count={3} />}

      {query.isError && (
        <ErrorState
          title="Could not load notifications"
          message={
            query.error instanceof Error
              ? query.error.message
              : "Unable to load notification history."
          }
          onRetry={() => void query.refetch()}
        />
      )}

      {!query.isLoading && !query.isError && (
        <Card className="overflow-hidden">
          <CardHeader>
            <CardTitle>Notification history</CardTitle>
            <CardDescription>
              Individual notification records stored in the system.
            </CardDescription>
          </CardHeader>
          <CardContent>
            {data.length === 0 ? (
              <EmptyState
                title="No notifications found"
                description={
                  search
                    ? "No notifications match your search criteria."
                    : "No notifications have been sent yet."
                }
              />
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-sm">
                  <thead>
                    <tr className="border-b border-border text-left text-xs font-semibold text-muted-foreground">
                      <th className="px-4 py-3">Title</th>
                      <th className="px-4 py-3">Recipient</th>
                      <th className="px-4 py-3">Role</th>
                      <th className="px-4 py-3">Created</th>
                      <th className="px-4 py-3">Status</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-border">
                    {data
                      .slice((page - 1) * pageSize, page * pageSize)
                      .map((item) => (
                        <tr key={item.id} className="hover:bg-muted/50">
                          <td className="px-4 py-3 text-sm font-medium text-foreground">
                            {item.title}
                          </td>
                          <td className="px-4 py-3 text-sm text-muted-foreground">
                            {item.user_name || "Unknown user"}
                          </td>
                          <td className="px-4 py-3 text-sm text-muted-foreground">
                            {item.user_role || "-"}
                          </td>
                          <td className="px-4 py-3 text-sm text-muted-foreground">
                            {new Date(item.created_at).toLocaleString()}
                          </td>
                          <td className="px-4 py-3">
                            <Badge
                              variant={
                                item.is_read ? "secondary" : "default"
                              }
                            >
                              {item.is_read ? "Read" : "Unread"}
                            </Badge>
                          </td>
                        </tr>
                      ))}
                  </tbody>
                </table>
              </div>
            )}
            {totalPages > 1 && (
              <div className="flex items-center justify-between px-4 py-3 border-t border-border">
                <p className="text-xs text-muted-foreground">
                  Showing page {page} of {totalPages}
                </p>
                <div className="flex items-center gap-1">
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={page === 1}
                    onClick={() => setPage(page - 1)}
                  >
                    <ChevronLeft className="h-3 w-3" />
                  </Button>
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={page === totalPages}
                    onClick={() => setPage(page + 1)}
                  >
                    <ChevronRight className="h-3 w-3" />
                  </Button>
                </div>
              </div>
            )}
          </CardContent>
        </Card>
      )}
    </div>
  );
}