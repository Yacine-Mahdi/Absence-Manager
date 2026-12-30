import type { Role } from "../api/types";

export interface NavItem {
  label: string;
  href: string;
  roles: readonly Role[];
}

const ALL_ROLES: readonly Role[] = ["EMPLOYEE", "MANAGER", "HR"];
const EMPLOYEE_AND_MANAGER: readonly Role[] = ["EMPLOYEE", "MANAGER"];
const MANAGER_AND_HR: readonly Role[] = ["MANAGER", "HR"];
const HR_ONLY: readonly Role[] = ["HR"];

/**
 * The navigation is data, not markup: nav-bar.ts only filters on `roles`.
 * To add a page, create its HTML file + script (see index.html), register the
 * HTML file in vite.config.ts, then add one line here.
 */
export const navItems: readonly NavItem[] = [
  { label: "Accueil", href: "/", roles: ALL_ROLES },
  { label: "Nouvelle demande", href: "/employee/new-request.html", roles: EMPLOYEE_AND_MANAGER },
  { label: "Mes demandes", href: "/employee/my-requests.html", roles: EMPLOYEE_AND_MANAGER },
  { label: "Absences de l'équipe", href: "/employee/team.html", roles: ALL_ROLES },
  { label: "Calendrier", href: "/calendar.html", roles: ALL_ROLES },
  { label: "Validation", href: "/manager/inbox.html", roles: MANAGER_AND_HR },
  { label: "Tableau de bord", href: "/manager/dashboard.html", roles: MANAGER_AND_HR },
  { label: "Équipes", href: "/hr/teams.html", roles: HR_ONLY },
  { label: "Utilisateurs", href: "/hr/users.html", roles: HR_ONLY },
  { label: "Jours fériés", href: "/hr/holidays.html", roles: HR_ONLY },
];
