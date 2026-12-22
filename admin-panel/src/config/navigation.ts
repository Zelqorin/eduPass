import type { LucideIcon } from "lucide-react";
import {
  LayoutDashboard,
  Radio,
  FileText,
  CheckSquare,
  Building2,
  GraduationCap,
  Users,
  Layers,
  UserCheck,
  Tags,
  GitBranch,
  Bell,
  BarChart3,
  ShieldCheck,
  Settings,
} from "lucide-react";
import type { WebRole } from "@/types/api";

export interface NavItem {
  id: string;
  label: string;
  path: string;
  icon: LucideIcon;
  section: "Overview" | "Operations" | "Institution" | "System";
  roles: readonly WebRole[];
  phase: 1 | 2 | 3 | 4;
  endpointHint: string;
  description: string;
}

export const NAV_ITEMS: readonly NavItem[] = [
  {
    id: "dashboard",
    label: "Dashboard",
    path: "/dashboard",
    icon: LayoutDashboard,
    section: "Overview",
    roles: ["admin", "principal", "hod", "faculty"],
    phase: 1,
    endpointHint: "GET /dashboard/{role}",
    description: "Role-specific institutional metrics, trends, and activity summary.",
  },
  {
    id: "live-monitoring",
    label: "Live Monitoring",
    path: "/monitoring",
    icon: Radio,
    section: "Operations",
    roles: ["admin", "principal", "hod", "faculty"],
    phase: 3,
    endpointHint: "GET /dashboard/faculty/currently-outside",
    description:
      "Real-time currently outside students determined from pass_verification_events (exit/entry scans).",
  },
  {
    id: "requests",
    label: "Permission Requests",
    path: "/requests",
    icon: FileText,
    section: "Operations",
    roles: ["admin", "principal", "hod", "faculty"],
    phase: 3,
    endpointHint: "GET /requests (extension)",
    description:
      "Institution-wide permission lifecycle, filters, supporting documents, and approval history.",
  },
  {
    id: "approvals",
    label: "Approval Management",
    path: "/approvals",
    icon: CheckSquare,
    section: "Operations",
    roles: ["principal", "hod", "faculty"],
    phase: 3,
    endpointHint: "GET /approvals/pending & POST /approvals/{id}/decision",
    description:
      "Role-scoped approval queues routed through the process_permission_approval RPC.",
  },
  {
    id: "departments",
    label: "Departments",
    path: "/departments",
    icon: Building2,
    section: "Institution",
    roles: ["admin", "principal"],
    phase: 2,
    endpointHint: "GET/POST /admin/academic/departments",
    description:
      "Create, edit, activate/deactivate departments, assign HODs, and review department statistics.",
  },
  {
    id: "students",
    label: "Students",
    path: "/students",
    icon: GraduationCap,
    section: "Institution",
    roles: ["admin", "hod", "faculty"],
    phase: 2,
    endpointHint: "POST /admin/users & GET /students (extension)",
    description:
      "Student directory, individual creation, CSV bulk import, section assignment, and permission history.",
  },
  {
    id: "faculty",
    label: "Faculty & HODs",
    path: "/faculty",
    icon: Users,
    section: "Institution",
    roles: ["admin", "principal", "hod"],
    phase: 2,
    endpointHint: "POST /admin/users & GET /faculty (extension)",
    description:
      "Faculty and HOD directories, account provisioning, department assignments, and approval stats.",
  },
  {
    id: "academic-structure",
    label: "Academic Structure",
    path: "/academic",
    icon: Layers,
    section: "Institution",
    roles: ["admin"],
    phase: 2,
    endpointHint: "POST /admin/academic/academic-years & /sections",
    description:
      "Configure Institution \u2192 Department \u2192 Academic Year \u2192 Section hierarchy (4 years, A\u2013F).",
  },
  {
    id: "faculty-assignments",
    label: "Faculty Assignments",
    path: "/assignments",
    icon: UserCheck,
    section: "Institution",
    roles: ["admin", "hod"],
    phase: 2,
    endpointHint: "POST /faculty/assign-section",
    description:
      "Assign, modify, and remove faculty-section mappings and monitor faculty workload.",
  },
  {
    id: "permission-categories",
    label: "Permission Categories",
    path: "/categories",
    icon: Tags,
    section: "System",
    roles: ["admin"],
    phase: 4,
    endpointHint: "GET/POST /admin/permission-types/",
    description:
      "Manage permission types, activation status, document requirements, and workflow linkage.",
  },
  {
    id: "workflows",
    label: "Approval Workflows",
    path: "/workflows",
    icon: GitBranch,
    section: "System",
    roles: ["admin"],
    phase: 4,
    endpointHint: "PUT /admin/permission-types/{id}/workflow",
    description:
      "Configure Faculty \u2192 HOD \u2192 optional Principal steps with safeguards for pending requests.",
  },
  {
    id: "notifications",
    label: "Notifications",
    path: "/notifications",
    icon: Bell,
    section: "System",
    roles: ["admin", "principal", "hod"],
    phase: 4,
    endpointHint: "GET /notifications (extension)",
    description:
      "Notification history, system announcements, templates, reminders, and delivery insights.",
  },
  {
    id: "reports",
    label: "Reports",
    path: "/reports",
    icon: BarChart3,
    section: "System",
    roles: ["admin", "principal", "hod"],
    phase: 4,
    endpointHint: "GET /reports/* (extension)",
    description:
      "Daily, student, section, department, category, approval, and outside reports with CSV/PDF export.",
  },
  {
    id: "audit-logs",
    label: "Audit Logs",
    path: "/audit-logs",
    icon: ShieldCheck,
    section: "System",
    roles: ["admin"],
    phase: 4,
    endpointHint: "GET /admin/audit-logs (extension)",
    description:
      "Append-only history of account, department, faculty assignment, and workflow changes.",
  },
  {
    id: "settings",
    label: "System Settings",
    path: "/settings",
    icon: Settings,
    section: "System",
    roles: ["admin"],
    phase: 4,
    endpointHint: "GET/PUT /admin/settings (extension)",
    description:
      "Institution profile, academic defaults, account policies, session rules, and notification config.",
  },
];

export const NAV_SECTIONS = [
  "Overview",
  "Operations",
  "Institution",
  "System",
] as const;

export function getNavItemsForRole(role: WebRole): NavItem[] {
  return NAV_ITEMS.filter((item) => item.roles.includes(role));
}
