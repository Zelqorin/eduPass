import { Server } from "lucide-react";
import type { NavItem } from "@/config/navigation";
import { PageHeader } from "@/components/shared/StateViews";
import { Badge } from "@/components/ui/badge";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";

export function ModulePlaceholderPage({ item }: { item: NavItem }) {
  const Icon = item.icon;

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow={`${item.section} \u00B7 Phase ${item.phase}`}
        title={item.label}
        description={item.description}
        actions={<Badge variant="outline">Awaiting backend phase {item.phase}</Badge>}
      />

      <Card>
        <CardHeader>
          <div className="mb-2 flex h-10 w-10 items-center justify-center rounded-lg bg-primary/10 text-primary">
            <Icon className="h-5 w-5" />
          </div>
          <CardTitle>{item.label} module scaffolded</CardTitle>
          <CardDescription>
            No mock data or nonfunctional controls are rendered. Connect this view to
            the shared FastAPI backend contract below once the corresponding endpoint
            is deployed.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <div className="flex items-center gap-2.5 rounded-lg border border-border bg-muted/50 px-3.5 py-2.5 text-xs">
            <Server className="h-4 w-4 shrink-0 text-primary" />
            <code className="font-mono text-foreground">{item.endpointHint}</code>
          </div>
        </CardContent>
      </Card>
    </div>
  );
}
