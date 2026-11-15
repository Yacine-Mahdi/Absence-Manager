import type { Role } from "../api/types";
import { el } from "../dom";
import { navItems } from "./nav";

/**
 * Side navigation: shows only the links the role may see and highlights the current page.
 * Hiding links is UX only: the server still checks every role.
 *
 *   const nav = renderNavBar(user.role, location.pathname);
 */
export function renderNavBar(role: Role, currentPath: string): HTMLElement {
  const nav = el("nav", { className: "nav", attrs: { "aria-label": "Navigation principale" } });
  const list = el("ul", { className: "nav__list" });

  for (const item of navItems) {
    if (!item.roles.includes(role)) continue;

    // `href` comes from our own navItems list (code), never from API data: safe for el().
    const link = el("a", { className: "nav__link", text: item.label, attrs: { href: item.href } });
    if (isCurrent(item.href, currentPath)) {
      link.classList.add("nav__link--active");
      link.setAttribute("aria-current", "page"); // tells screen readers "you are here"
    }

    const listItem = el("li", { className: "nav__item" });
    listItem.append(link);
    list.append(listItem);
  }

  nav.append(list);
  return nav;
}

/** "/", "/index.html" and "/teams.html/" style differences must not break the highlight. */
function isCurrent(href: string, path: string): boolean {
  const normalize = (value: string) => value.replace(/\/index\.html$/, "/").replace(/\/$/, "") || "/";
  return normalize(href) === normalize(path);
}
