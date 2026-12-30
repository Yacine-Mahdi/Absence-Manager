import { ApiException } from "../api/client";
import { markAllNotificationsRead, markNotificationRead } from "../api/notifications";
import type { NotificationDto, NotificationType, Role } from "../api/types";
import { errorMessage } from "../components/form-error";
import { showToast } from "../components/toast";
import { el } from "../dom";
import { start as startPolling, stop as stopPolling } from "../notifications/poller";
import { navItems } from "./nav";

/**
 * Side navigation: shows only the links the role may see and highlights the current page.
 * Hiding links is UX only: the server still checks every role.
 * Also mounts the notification bell, which polls unread notifications while the tab is visible.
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

  nav.append(list, createNotificationBell(role));
  return nav;
}

/** "/", "/index.html" and "/teams.html/" style differences must not break the highlight. */
function isCurrent(href: string, path: string): boolean {
  const normalize = (value: string) => value.replace(/\/index\.html$/, "/").replace(/\/$/, "") || "/";
  return normalize(href) === normalize(path);
}

/**
 * Unread-only notification bell. The panel lists the unread items delivered by listNotifications(true)
 * (already newest first and capped at 50 by the API/mock helper).
 */
function createNotificationBell(role: Role): HTMLElement {
  const panelId = "notification-bell-panel";
  const wrapper = el("div", { className: "notification-bell" });
  const toggleButton = el("button", {
    className: "notification-bell__toggle",
    text: "Notifications",
    attrs: { type: "button", "aria-expanded": "false", "aria-controls": panelId },
  });
  const countBadge = el("span", { className: "notification-bell__count", text: "0" });
  toggleButton.append(countBadge);

  const panel = el("div", {
    className: "notification-bell__panel",
    attrs: { id: panelId, role: "region", "aria-label": "Notifications non lues" },
  });
  panel.hidden = true; // .notification-bell__panel sets no `display`, so [hidden] is not overridden.

  const header = el("div", { className: "notification-bell__header" });
  const title = el("p", { className: "notification-bell__title", text: "Non lues" });
  const markAllButton = el("button", {
    className: "notification-bell__mark-all",
    text: "Tout marquer comme lu",
    attrs: { type: "button" },
  });
  header.append(title, markAllButton);

  const listElement = el("ul", { className: "notification-bell__list" });
  const emptyState = el("p", {
    className: "notification-bell__empty",
    text: "Aucune notification non lue",
  });

  panel.append(header, listElement, emptyState);
  wrapper.append(toggleButton, panel);

  let unreadItems: NotificationDto[] = [];
  let renderedKey = "";
  const pendingIds = new Set<number>();
  let markingAll = false;
  let lastMutationAt = 0;

  function renderItems(): void {
    const count = unreadItems.length;
    countBadge.textContent = String(count);
    toggleButton.setAttribute(
      "aria-label",
      count === 0 ? "Notifications (aucune non lue)" : `Notifications (${count} non lue${count > 1 ? "s" : ""})`,
    );
    emptyState.hidden = count > 0;
    markAllButton.disabled = markingAll || count === 0;

    // Keep existing DOM nodes (and keyboard focus) when a background poll returns the same state.
    const key = `${markingAll}|${unreadItems.map((n) => `${n.id}:${pendingIds.has(n.id)}`).join(",")}`;
    if (key === renderedKey) return;
    renderedKey = key;

    listElement.replaceChildren();
    for (const item of unreadItems) {
      const itemButton = el("button", {
        className: "notification-bell__item-button",
        text: notificationSentence(item),
        attrs: { type: "button" },
      });
      itemButton.disabled = markingAll || pendingIds.has(item.id);
      itemButton.addEventListener("click", () => {
        void readAndOpen(item);
      });
      const listItem = el("li", { className: "notification-bell__item" });
      listItem.append(itemButton);
      listElement.append(listItem);
    }
  }

  function handleActionError(error: unknown): void {
    // On 401 client.ts already redirects to /login.html; docs/frontend-components.md says not to toast 401.
    if (error instanceof ApiException && error.status === 401) {
      stopPolling();
      return;
    }
    showToast(errorMessage(error), "error");
  }

  async function readAndOpen(item: NotificationDto): Promise<void> {
    if (pendingIds.has(item.id) || markingAll) return;
    pendingIds.add(item.id);
    renderItems();

    let read = false;
    try {
      await markNotificationRead(item.id); // notification PK, never payload.requestId
      lastMutationAt = performance.now();
      unreadItems = unreadItems.filter((n) => n.id !== item.id);
      read = true;
    } catch (error) {
      handleActionError(error);
    } finally {
      pendingIds.delete(item.id);
      renderItems();
    }

    if (read) window.location.assign(destinationFor(item.type, role));
  }

  async function markAllRead(): Promise<void> {
    if (markingAll || unreadItems.length === 0) return;
    markingAll = true;
    renderItems();
    try {
      await markAllNotificationsRead();
      lastMutationAt = performance.now();
      unreadItems = [];
    } catch (error) {
      handleActionError(error);
    } finally {
      markingAll = false;
      renderItems();
    }
  }

  toggleButton.addEventListener("click", () => {
    panel.hidden = !panel.hidden;
    toggleButton.setAttribute("aria-expanded", String(!panel.hidden));
  });

  markAllButton.addEventListener("click", () => {
    void markAllRead();
  });

  wrapper.addEventListener("keydown", (event) => {
    if (event.key !== "Escape" || panel.hidden) return;
    panel.hidden = true;
    toggleButton.setAttribute("aria-expanded", "false");
    toggleButton.focus();
  });

  renderItems();
  startPolling((unread, requestedAt) => {
    // A fetch started before the last confirmed read/mark-all may hold pre-mutation data: drop it.
    if (requestedAt <= lastMutationAt) return;
    unreadItems = unread;
    renderItems();
  });

  return wrapper;
}

function notificationSentence(item: NotificationDto): string {
  const { payload } = item;
  switch (item.type) {
    case "REQUEST_RECEIVED":
      return `Nouvelle demande de ${payload.employeeName} du ${shortDate(payload.startDate)} au ${shortDate(payload.endDate)}`;
    case "DECISION_MADE":
      // Spec gives the APPROVED example; REJECTED wording follows the same pattern when status is set.
      return payload.status === "REJECTED" ? "Votre demande a été refusée" : "Votre demande a été approuvée";
    case "REQUEST_CANCELLED":
      return `La demande de ${payload.employeeName} du ${shortDate(payload.startDate)} au ${shortDate(payload.endDate)} a été annulée`;
    default:
      return `Demande du ${shortDate(payload.startDate)} au ${shortDate(payload.endDate)}`;
  }
}

function shortDate(isoDate: string): string {
  return isoDate.length >= 10 ? `${isoDate.slice(8, 10)}/${isoDate.slice(5, 7)}` : isoDate;
}

/**
 * Fixed code-owned URLs only. No request-detail page or query-parameter convention exists in the app.
 * `REQUEST_CANCELLED` lands on the inbox, which only lists PENDING requests (see docs/frontend-components.md).
 */
function destinationFor(type: NotificationType, role: Role): string {
  if (type === "DECISION_MADE") {
    return role === "EMPLOYEE" || role === "MANAGER" ? "/employee/my-requests.html" : "/";
  }
  // Manager and HR can both open /manager/inbox.html. EMPLOYEE can only appear here with mock fixtures,
  // so fall back to a page EMPLOYEE may open instead of bouncing to /?access=denied.
  return role === "MANAGER" || role === "HR" ? "/manager/inbox.html" : "/employee/my-requests.html";
}

/**
 * Shows a count next to a nav link, e.g. pending requests next to "Validation". 0 removes it.
 * The count is a convenience; the page itself is the source of truth. Added by S2-22.
 *
 *   setNavCount("/manager/inbox.html", items.length);
 */
export function setNavCount(href: string, count: number): void {
  const link = document.querySelector<HTMLAnchorElement>(`.nav__link[href="${href}"]`);
  if (!link) return;
  link.querySelector(".nav__count")?.remove();
  if (count <= 0) return;
  // aria-label: screen readers say "3 en attente" instead of a bare "3".
  link.append(el("span", { className: "nav__count", text: String(count), attrs: { "aria-label": `${count} en attente` } }));
}
