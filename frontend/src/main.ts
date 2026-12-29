import "./styles";
import "./components/status-badge";
import type { Role } from "./api/types";
import { requireUser } from "./auth/session";
import { showToast } from "./components/toast";
import { el } from "./dom";
import { renderShell } from "./layout/shell";

// Temporary demo value until GET /api/auth/me exposes paidLeaveBalance (S2-09).
const TEMPORARY_DEMO_PAID_LEAVE_BALANCE_DAYS = 12;

interface QuickLink {
  label: string;
  href: string;
  roles: readonly Role[];
}

const QUICK_LINKS: readonly QuickLink[] = [
  { label: "Nouvelle demande", href: "/employee/new-request.html", roles: ["EMPLOYEE", "MANAGER"] },
  { label: "Mes demandes", href: "/employee/my-requests.html", roles: ["EMPLOYEE", "MANAGER"] },
  { label: "Validation", href: "/manager/inbox.html", roles: ["MANAGER", "HR"] },
  { label: "Équipes", href: "/hr/teams.html", roles: ["HR"] },
  { label: "Utilisateurs", href: "/hr/users.html", roles: ["HR"] },
  { label: "Jours fériés", href: "/hr/holidays.html", roles: ["HR"] },
];

async function start() {
  const app = document.getElementById("app");
  if (!app) return;

  const user = await requireUser();
  if (!user) return;

  const content = el("section");
  content.append(el("h1", { text: `Bonjour ${user.fullName}` }));

  if (user.role === "EMPLOYEE" || user.role === "MANAGER") {
    const balanceCard = el("section", { className: "card" });
    balanceCard.append(
      el("p", { className: "card__title", text: "Solde de congés payés (démo temporaire)" }),
      el("p", { text: `${TEMPORARY_DEMO_PAID_LEAVE_BALANCE_DAYS} jours` }),
      el("p", {
        text: "Valeur temporaire affichée en attendant l'API /api/auth/me (S2-09). Ce n'est pas une donnée du backend.",
      }),
    );
    content.append(balanceCard);
  }

  const linksSection = el("section");
  linksSection.append(el("h2", { text: "Accès rapides" }));
  const list = el("ul");
  for (const link of QUICK_LINKS) {
    if (!link.roles.includes(user.role)) continue;
    const item = el("li");
    item.append(el("a", { text: link.label, attrs: { href: link.href } }));
    list.append(item);
  }
  linksSection.append(list);
  content.append(linksSection);

  app.replaceChildren(renderShell({ user }, content));

  const url = new URL(location.href);
  if (url.searchParams.get("access") === "denied") {
    url.searchParams.delete("access");
    history.replaceState(history.state, "", url);
    showToast("Vous n’avez pas accès à cette page.", "error");
  }
}

start().catch((e) => console.error(e));
