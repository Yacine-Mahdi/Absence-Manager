import { logout } from "../api/auth";
import type { MeDto } from "../api/types";
import { navItems } from "./nav";

export interface ShellOptions {
  user: MeDto;
  /** Used to highlight the active link. Defaults to the current URL path. */
  currentPath?: string;
}

/**
 * Builds the shared app shell and returns it. The caller mounts it, e.g.
 * `app.replaceChildren(renderShell({ user }, content))`.
 */
export function renderShell(options: ShellOptions, content: HTMLElement): HTMLElement {
  const { user } = options;
  const currentPath = options.currentPath ?? window.location.pathname;

  const shell = document.createElement("div");
  shell.className = "shell";

  const skipLink = document.createElement("a");
  skipLink.className = "skip-link";
  skipLink.href = "#main-content";
  skipLink.textContent = "Aller au contenu";

  const topbar = document.createElement("header");
  topbar.className = "topbar";

  const brand = document.createElement("a");
  brand.className = "topbar__brand";
  brand.href = "/";
  brand.textContent = "Gestion des absences";

  const userInfo = document.createElement("span");
  userInfo.className = "topbar__user";
  userInfo.textContent = `${user.fullName} (${user.role})`;

  const logoutButton = document.createElement("button");
  logoutButton.className = "btn";
  logoutButton.type = "button";
  logoutButton.textContent = "Se déconnecter";
  logoutButton.addEventListener("click", async () => {
    await logout();
    location.href = "/login.html";
  });

  topbar.append(brand, userInfo, logoutButton);

  const nav = document.createElement("nav");
  nav.className = "nav";
  nav.setAttribute("aria-label", "Navigation principale");

  const list = document.createElement("ul");
  list.className = "nav__list";

  for (const item of navItems) {
    if (!item.roles.includes(user.role)) continue;

    const listItem = document.createElement("li");
    listItem.className = "nav__item";

    const link = document.createElement("a");
    link.className = "nav__link";
    link.href = item.href;
    link.textContent = item.label;

    if (isCurrent(item.href, currentPath)) {
      link.classList.add("nav__link--active");
      link.setAttribute("aria-current", "page");
    }

    listItem.append(link);
    list.append(listItem);
  }

  nav.append(list);

  const main = document.createElement("main");
  main.className = "content";
  main.id = "main-content";
  main.tabIndex = -1;
  main.append(content);

  shell.append(skipLink, topbar, nav, main);
  return shell;
}

function isCurrent(href: string, path: string): boolean {
  const normalize = (value: string) => value.replace(/\/index\.html$/, "/").replace(/\/$/, "") || "/";
  return normalize(href) === normalize(path);
}
