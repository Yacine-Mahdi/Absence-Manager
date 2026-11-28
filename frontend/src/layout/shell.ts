import type { MeDto } from "../api/types";
import { signOut } from "../auth/session";
import { showToast } from "../components/toast";
import { confirmDialog } from "../components/confirm-dialog";
import { el } from "../dom";
import { renderNavBar } from "./nav-bar";

export interface ShellOptions {
  user: MeDto;
  /** Used to highlight the active link. Defaults to the current URL path. */
  currentPath?: string;
}

/**
 * Builds the shared app shell and returns it. The caller mounts it, e.g.
 * `app.replaceChildren(renderShell({ user }, content))`.
 * The shell only assembles the pieces: skip link, topbar, nav bar (nav-bar.ts), content.
 */
export function renderShell(options: ShellOptions, content: HTMLElement): HTMLElement {
  const { user } = options;
  const currentPath = options.currentPath ?? window.location.pathname;

  const shell = el("div", { className: "shell" });
  const skipLink = el("a", { className: "skip-link", text: "Aller au contenu", attrs: { href: "#main-content" } });

  // tabindex -1: the skip link can move the focus to <main> without adding it to the Tab order.
  const main = el("main", { className: "content", attrs: { id: "main-content", tabindex: "-1" } });
  main.append(content);

  shell.append(skipLink, renderTopbar(user), renderNavBar(user.role, currentPath), main);
  return shell;
}

function renderTopbar(user: MeDto): HTMLElement {
  const topbar = el("header", { className: "topbar" });
  const brand = el("a", { className: "topbar__brand", text: "Gestion des absences", attrs: { href: "/" } });
  // User data goes in `text` (textContent), never in HTML.
  const userInfo = el("span", { className: "topbar__user", text: `${user.fullName} (${user.role})` });

  const logoutButton = el("button", { className: "btn", text: "Se déconnecter", attrs: { type: "button" } });
  logoutButton.addEventListener("click", async () => {
    const confirmed = await confirmDialog("Voulez-vous vraiment vous déconnecter ?", {
      confirmLabel: "Se déconnecter",
    });
    if (!confirmed) return;

    logoutButton.disabled = true;
    try {
      await signOut();
    } catch {
      logoutButton.disabled = false;
      showToast("La déconnexion a échoué. Réessayez.", "error");
      logoutButton.focus();
    }
  });

  topbar.append(brand, userInfo, logoutButton);
  return topbar;
}
