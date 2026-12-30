import "../styles";
import "../styles/pages/my-requests.css";
import { ApiException } from "../api/client";
import { leaveTypeLabel } from "../api/leaveTypes";
import { me } from "../api/auth";
import { cancelRequest, myRequests } from "../api/requests";
import type { LeaveRequestDto, LeaveStatus } from "../api/types";
import { requireRole } from "../auth/session";
import { confirmDialog } from "../components/confirm-dialog";
import { ruleLabel, ruleMessage } from "../components/form-error";
import "../components/status-badge";
import { statusLabel } from "../components/status-badge";
import { showToast } from "../components/toast";
import { el } from "../dom";
import { renderShell } from "../layout/shell";

const STATUSES: readonly LeaveStatus[] = ["PENDING", "APPROVED", "REJECTED", "CANCELLED"];
const COLUMNS = ["Type", "Période", "Jours ouvrés", "Statut", "Détails", "Soumise le", "Actions"];

const dayCount = new Intl.NumberFormat("fr-FR", { maximumFractionDigits: 1 });

// Elements filled by refresh(). Created once in start().
interface View {
  filter: HTMLSelectElement;
  balance: HTMLParagraphElement;
  tableArea: HTMLDivElement;
}

// Each refresh gets a number. An answer that arrives after a newer refresh started
// is ignored, so a slow old answer never overwrites the list of the current filter.
let lastRefresh = 0;

async function start(): Promise<void> {
  const app = document.getElementById("app");
  if (!app) return;

  // The server also checks the role; this only avoids showing an empty page to HR.
  const user = await requireRole(["EMPLOYEE", "MANAGER"]);
  if (!user) return;

  const filter = el("select", { attrs: { id: "my-requests-status", name: "status" } });
  filter.append(el("option", { text: "Tous les statuts", attrs: { value: "" } }));
  for (const status of STATUSES) {
    filter.append(el("option", { text: statusLabel(status), attrs: { value: status } }));
  }
  const filterField = el("div", { className: "form-field my-requests__filter" });
  filterField.append(el("label", { text: "Statut", attrs: { for: "my-requests-status" } }), filter);

  // aria-live: screen readers announce the new balance after a cancel (6 -> 10).
  // tabindex -1: the focus can be moved here after a cancel, without adding it to the Tab order.
  const balance = el("p", { className: "my-requests__balance", attrs: { "aria-live": "polite", tabindex: "-1" } });

  const header = el("div", { className: "my-requests__header" });
  const titleBlock = el("div");
  titleBlock.append(el("h1", { className: "my-requests__title", text: "Mes demandes", attrs: { id: "my-requests-title" } }), balance);
  header.append(titleBlock, filterField);

  const tableArea = el("div", { className: "my-requests__table" });
  const content = el("section", { className: "my-requests" });
  content.append(header, tableArea);
  app.replaceChildren(renderShell({ user }, content));

  const view: View = { filter, balance, tableArea };
  filter.addEventListener("change", () => void refresh(view));
  await refresh(view);
}

/**
 * Reloads the list AND the balance from the server.
 * We reload after every change instead of editing the row in place ("optimistic UI"):
 * the server is the only one who knows the real result (restored days, a status changed
 * by the manager meanwhile...), so the page always shows the server's truth.
 */
async function refresh(view: View): Promise<void> {
  const id = ++lastRefresh;
  const status = (view.filter.value || undefined) as LeaveStatus | undefined;
  view.tableArea.replaceChildren(el("p", { className: "my-requests__info", text: "Chargement…" }));

  // Both calls start at the same time; the list does not wait for the balance.
  const [listResult, balanceResult] = await Promise.allSettled([myRequests(status), currentBalance()]);
  if (id !== lastRefresh) return; // a newer refresh started: drop this old answer

  renderBalance(view.balance, balanceResult.status === "fulfilled" ? balanceResult.value : null);

  if (listResult.status === "rejected") {
    renderLoadError(view, listResult.reason);
    return;
  }
  view.tableArea.replaceChildren(renderTable(listResult.value, view));
}

/**
 * Paid leave balance, read fresh from GET /api/auth/me (not the session cached by requireRole),
 * so it is up to date after a cancel. null for HR, or while the backend has no paidLeaveBalance (S2-09).
 */
async function currentBalance(): Promise<number | null> {
  const user = await me();
  return typeof user.paidLeaveBalance === "number" ? user.paidLeaveBalance : null;
}

function renderBalance(target: HTMLElement, days: number | null): void {
  target.textContent =
    days === null
      ? "Solde de congés payés : non disponible"
      : `Solde de congés payés : ${dayCount.format(days)} jour${days >= 2 ? "s" : ""}`;
}

function renderLoadError(view: View, error: unknown): void {
  const box = el("div", { className: "my-requests__error", attrs: { role: "alert" } });
  const retry = el("button", { className: "btn", text: "Réessayer", attrs: { type: "button" } });
  retry.addEventListener("click", () => void refresh(view));
  box.append(el("p", { className: "my-requests__error-message", text: ruleMessage(error) }), retry);
  view.tableArea.replaceChildren(box);
}

function renderTable(requests: LeaveRequestDto[], view: View): HTMLElement {
  const wrapper = el("div", { className: "table__wrapper" });
  // The page title names the table for screen readers.
  const table = el("table", { className: "table", attrs: { "aria-labelledby": "my-requests-title" } });

  const headRow = el("tr");
  for (const label of COLUMNS) {
    headRow.append(el("th", { className: "table__head-cell table__head-cell--sticky", text: label, attrs: { scope: "col" } }));
  }
  table.createTHead().append(headRow);

  const body = table.createTBody();
  if (requests.length === 0) {
    const row = el("tr", { className: "table__row--empty" });
    row.append(el("td", { className: "table__cell", text: "Aucune demande", attrs: { colspan: String(COLUMNS.length) } }));
    body.append(row);
  }
  for (const request of requests) body.append(renderRow(request, view));

  wrapper.append(table);
  return wrapper;
}

function renderRow(request: LeaveRequestDto, view: View): HTMLTableRowElement {
  const row = el("tr");
  // Every value goes through `text` (textContent): no innerHTML with API data.
  const statusCell = el("td", { className: "table__cell" });
  statusCell.append(el("status-badge", { attrs: { status: request.status } }));

  const actionsCell = el("td", { className: "table__cell table__cell--actions" });
  if (canCancel(request)) actionsCell.append(renderCancelButton(request, view));

  row.append(
    el("td", { className: "table__cell my-requests__nowrap", text: leaveTypeLabel(request.typeCode) }),
    el("td", { className: "table__cell my-requests__nowrap", text: `${formatDate(request.startDate)} → ${formatDate(request.endDate)}` }),
    el("td", { className: "table__cell", text: dayCount.format(request.workingDays) }),
    statusCell,
    renderDetails(request),
    el("td", { className: "table__cell my-requests__nowrap", text: formatDate(request.submittedAt) }),
    actionsCell,
  );
  return row;
}

/** Reason of a refusal, and the justification reference (shown here because this page lists the owner's own requests, D6). */
function renderDetails(request: LeaveRequestDto): HTMLTableCellElement {
  const cell = el("td", { className: "table__cell my-requests__details" });

  if (request.status === "REJECTED") {
    // Refused at entry: a rule code. Refused by the manager: a comment.
    const reason = request.rejectionRule
      ? ruleLabel(request.rejectionRule)
      : request.decisionComment
        ? `Refusée par ${request.decidedByName ?? "le manager"} : ${request.decisionComment}`
        : "Motif non précisé";
    cell.append(el("p", { className: "my-requests__reason", text: reason }));
  }
  if (request.justificationRef) {
    cell.append(el("p", { className: "my-requests__note", text: `Justificatif : ${request.justificationRef}` }));
  }
  if (cell.childElementCount === 0) cell.textContent = "—";
  return cell;
}

function renderCancelButton(request: LeaveRequestDto, view: View): HTMLButtonElement {
  const label = "Annuler";
  const button = el("button", {
    className: "btn btn--danger",
    text: label,
    // The visible text is short; screen readers get which request it is.
    attrs: { type: "button", "aria-label": `Annuler la demande du ${formatDate(request.startDate)} au ${formatDate(request.endDate)}` },
  });

  button.addEventListener("click", async () => {
    // Only an approved PAID request had days deducted (D8), so only then is the balance restored.
    const restoresBalance = request.status === "APPROVED" && request.typeCode === "PAID";
    const confirmed = await confirmDialog(
      restoresBalance ? "Annuler cette demande ? Le solde sera restitué." : "Annuler cette demande ?",
      // The default "Annuler" for "no" would be confusing next to "cancel the request".
      { confirmLabel: "Annuler la demande", cancelLabel: "Garder la demande" },
    );
    if (!confirmed) return;

    // Disabled during the call: a double click must not send two cancels.
    button.disabled = true;
    button.textContent = "Annulation…";
    try {
      await cancelRequest(request.id);
      showToast("Demande annulée", "success");
    } catch (error: unknown) {
      showToast(ruleMessage(error), "error");
      // 409 (already cancelled/decided) or 404: the server state changed, so reload to show it.
      // Any other error (network...): nothing changed, let the user try again.
      const stateChanged = error instanceof ApiException && (error.status === 409 || error.status === 404);
      if (!stateChanged) {
        button.disabled = false;
        button.textContent = label;
        return;
      }
    }
    await refresh(view);
    view.balance.focus(); // the clicked button is gone: put the focus on the updated balance
  });
  return button;
}

/** PENDING, or APPROVED and not started yet. The server checks again: this only hides a useless button. */
function canCancel(request: LeaveRequestDto): boolean {
  if (request.status === "PENDING") return true;
  // ISO dates compare correctly as strings ("2027-09-13" > "2027-08-31").
  return request.status === "APPROVED" && request.startDate > todayIso();
}

/** Today as "YYYY-MM-DD" in local time (toISOString() would give the UTC day). */
function todayIso(): string {
  const now = new Date();
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

/** "2027-08-09" or "2027-08-09T10:15:00" -> "09/08/2027", without new Date() (no time-zone shift). */
function formatDate(iso: string): string {
  const [year, month, day] = iso.slice(0, 10).split("-");
  return `${day}/${month}/${year}`;
}

start().catch((error: unknown) => {
  console.error(error);
});
