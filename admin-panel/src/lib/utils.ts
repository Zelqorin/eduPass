import { type ClassValue, clsx } from "clsx";
import { twMerge } from "tailwind-merge";

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}

export function getInitials(name: string): string {
  return name
    .split(" ")
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase() ?? "")
    .join("") || "EP";
}

export function formatRoleLabel(role: string): string {
  switch (role) {
    case "admin":
      return "Admin";
    case "principal":
      return "Principal";
    case "hod":
      return "HOD";
    case "faculty":
      return "Faculty";
    case "student":
      return "Student";
    default:
      return role;
  }
}
