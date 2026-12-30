import "../styles";
import "../styles/pages/inbox.css";
import { ApiException } from "../api/client";
import { approve, inbox, reject } from "../api/inbox";
import { leaveTypeLabel } from "../api/leaveTypes";
import type { CoverageDayDto, InboxItemDto } from "../api/types";
import { requireRole } from "../auth/session";
import { confirmDialog } from "../components/confirm-dialog";
import { ruleMessage } from "../components/form-error";
import { showToast } from "../components/toast";
import { el } from "../dom";
import { setNavCount } from "../layout/nav-bar";
import { renderShell } from "../layout/shell";
import { renderOptimizer } from "./optimizer";

const INBOX_HREF = "/manager/inbox.html";
const COMMENT_MAX = 300; // same limit as the server (RejectRequest)
const COLUMNS = ["Employé", "Type", "Période", "Jours ouvrés", "Soumise le", "Actions"];

const dayCount = new Intl.NumberFormat("fr-FR", { maximumFractionDigits: 1 });

// Each refresh gets a number; an older answer that arrives late is dropped (see myRequests.ts).
let lastRefresh = 0;

async function start(): Promise<void> {
  const app = document.getElementById("app");
  if (!app) return;

  // Manager: pending requests of the team. HR: pending requests of managers. The server decides who sees what.
  const user = await requireRole(["MANAGER", "HR"]);
  if (!user) return;

  const tableArea = el("div", { className: "inbox__table" });
  const content = el("section", { className: "inbox" });
  content.append(
    el("h1", { className: "inbox__title", text: "Demandes à valider", attrs: { id: "inbox-title" } }),
    tableArea,
    renderOptimizer(user, () => refresh(tableArea)),
  );
  app.replaceChildren(renderShell({ user }, content));

  await refresh(tableArea);
}

/**
 * Reloads the list from the server after every decision.
 * The coverage of the other rows can change when one request is approved,
 * and only the server computes coverage: the browser never does.
 */
async function refresh(tableArea: HTMLElement): Promise<void> {
  const id = ++lastRefresh;
  tableArea.replaceChildren(el("p", { className: "inbox__info", text: "Chargement…" }));

  let items: InboxItemDto[];
  try {
    items = await inbox("PENDING");
  } catch (error: unknown) {
    if (id !== lastRefresh) return;
    const box = el("div", { className: "inbox__error", attrs: { role: "alert" } });
    const retry = el("button", { className: "btn", text: "Réessayer", attrs: { type: "button" } });
    retry.addEventListener("click", () => void refresh(tableArea));
    box.append(el("p", { className: "inbox__error-message", text: ruleMessage(error) }), retry);
    tableArea.replaceChildren(box);
    return;
  }
  if (id !== lastRefresh) return; // a newer refresh started: drop this old answer

  // Same call feeds the nav badge: no second request to the server.
  setNavCount(INBOX_HREF, items.length);
  tableArea.replaceChildren(renderTable(items, tableArea));
}

function renderTable(items: InboxItemDto[], tableArea: HTMLElement): HTMLElement {
  const wrapper = el("div", { className: "table__wrapper" });
  const table = el("table", { className: "table", attrs: { "aria-labelledby": "inbox-title" } });

  const headRow = el("tr");
  for (const label of COLUMNS) {
    headRow.append(el("th", { className: "table__head-cell table__head-cell--sticky", text: label, attrs: { scope: "col" } }));
  }
  table.createTHead().append(headRow);

  const body = table.createTBody();
  if (items.length === 0) {
    const row = el("tr", { className: "table__row--empty" });
    row.append(el("td", { className: "table__cell", text: "Aucune demande en attente", attrs: { colspan: String(COLUMNS.length) } }));
    body.append(row);
  }
  for (const item of items) {
    body.append(renderRow(item, tableArea));
    // The warning is shown BEFORE any click, on its own full-width row under the request.
    if (item.coverageAlerts.length > 0) body.append(renderAlertRow(item.coverageAlerts));
  }

  wrapper.append(table);
  return wrapper;
}

function renderRow(item: InboxItemDto, tableArea: HTMLElement): HTMLTableRowElement {
  const request = item.request;
  const row = el("tr");

  const typeCell = el("td", { className: "table__cell inbox__nowrap", text: leaveTypeLabel(request.typeCode) });
  // The server sends the reference only to the team manager and HR (D6). We show what we receive.
  if (request.justificationRef) {
    const details = el("details", { className: "inbox__justification" });
    details.append(
      el("summary", { text: "Justificatif" }),
      el("p", { className: "inbox__justification-ref", text: `Référence : ${request.justificationRef}` }),
    );
    typeCell.append(details);
  }

  const approveButton = el("button", {
    className: "btn btn--primary",
    text: "Approuver",
    attrs: { type: "button", "aria-label": `Approuver la demande de ${request.userFullName}` },
  });
  const rejectButton = el("button", {
    className: "btn btn--danger",
    text: "Refuser",
    attrs: { type: "button", "aria-label": `Refuser la demande de ${request.userFullName}` },
  });
  const buttons = [approveButton, rejectButton];
  approveButton.addEventListener("click", () => void onApprove(item, buttons, tableArea));
  rejectButton.addEventListener("click", () => void onReject(item, buttons, tableArea));

  const actions = el("td", { className: "table__cell table__cell--actions" });
  const group = el("div", { className: "inbox__actions" });
  group.append(approveButton, rejectButton);
  actions.append(group);

  row.append(
    el("td", { className: "table__cell", text: request.userFullName }),
    typeCell,
    el("td", { className: "table__cell inbox__nowrap", text: `${formatDate(request.startDate)} → ${formatDate(request.endDate)}` }),
    el("td", { className: "table__cell", text: dayCount.format(request.workingDays) }),
    el("td", { className: "table__cell inbox__nowrap", text: formatDate(request.submittedAt) }),
    actions,
  );
  return row;
}

function renderAlertRow(days: CoverageDayDto[]): HTMLTableRowElement {
  const row = el("tr");
  const cell = el("td", { className: "table__cell inbox__alert", attrs: { colspan: String(COLUMNS.length) } });
  // Words + numbers, not only a colour. The numbers come from the server (coverageAlerts).
  cell.textContent = `Sous l'effectif minimum : ${days.map(shortDay).join(", ")}`;
  row.append(cell);
  return row;
}

/**
 * Two-step confirmation: try without confirming; the server answers 409 MIN_COVERAGE
 * with the days; the manager sees them and confirms; we send again with coverageConfirmed = true.
 * The server decides when an alert exists. The browser only shows it.
 */
async function onApprove(item: InboxItemDto, buttons: HTMLButtonElement[], tableArea: HTMLElement): Promise<void> {
  setBusy(buttons, true);
  try {
    await approve(item.request.id, false);
  } catch (error: unknown) {
    if (!isCoverageAlert(error)) {
      await handleDecisionError(error, buttons, tableArea);
      return;
    }
    const days = error.body.days ?? [];
    const confirmed = await confirmDialog(
      `Approuver la demande de ${item.request.userFullName} fera passer l'équipe sous l'effectif minimum :`,
      { details: days.map(longDay), cancelLabel: "Annuler", confirmLabel: "Confirmer malgré l'alerte" },
    );
    if (!confirmed) {
      setBusy(buttons, false);
      return;
    }
    try {
      await approve(item.request.id, true);
    } catch (secondError: unknown) {
      await handleDecisionError(secondError, buttons, tableArea);
      return;
    }
  }
  showToast(`Demande de ${item.request.userFullName} approuvée`, "success");
  await refresh(tableArea);
}

async function onReject(item: InboxItemDto, buttons: HTMLButtonElement[], tableArea: HTMLElement): Promise<void> {
  setBusy(buttons, true);
  const comment = await askRejectComment(item.request.userFullName, suggestReason(item.coverageAlerts));
  if (comment === null) {
    setBusy(buttons, false);
    return;
  }
  try {
    await reject(item.request.id, comment);
  } catch (error: unknown) {
    await handleDecisionError(error, buttons, tableArea);
    return;
  }
  showToast(`Demande de ${item.request.userFullName} refusée`, "success");
  await refresh(tableArea);
}

/**
 * One place for decision errors.
 * 409 (already decided, balance too low now) or 404: the server state changed, so we reload.
 * 403 SELF_APPROVAL or a network error: nothing changed, the buttons come back.
 */
async function handleDecisionError(error: unknown, buttons: HTMLButtonElement[], tableArea: HTMLElement): Promise<void> {
  showToast(ruleMessage(error), "error");
  const stateChanged = error instanceof ApiException && (error.status === 409 || error.status === 404);
  if (stateChanged) {
    await refresh(tableArea);
  } else {
    setBusy(buttons, false);
  }
}

/** 409 with rule MIN_COVERAGE: the only error that leads to the confirm step. Narrows `error` for TypeScript. */
function isCoverageAlert(error: unknown): error is ApiException {
  return error instanceof ApiException && error.status === 409 && error.body.rule === "MIN_COVERAGE";
}

/** Both buttons of the row are disabled during an action: no double approve, no approve + reject. */
function setBusy(buttons: HTMLButtonElement[], busy: boolean): void {
  for (const button of buttons) button.disabled = busy;
}

/**
 * Dialog with a required comment (max 300 characters, live counter).
 * Resolves the trimmed comment, or null when the manager cancels.
 */
function askRejectComment(employeeName: string, suggestion: string | null): Promise<string | null> {
  const dialog = el("dialog", { className: "dialog", attrs: { "aria-labelledby": "reject-title" } });
  const form = el("form", { className: "inbox__reject-form", attrs: { novalidate: "" } });

  const field = el("div", { className: "form-field" });
  const textarea = el("textarea", {
    className: "inbox__comment",
    attrs: { id: "reject-comment", name: "comment", rows: "4", maxlength: String(COMMENT_MAX), "aria-describedby": "reject-counter reject-error" },
  });
  const counter = el("p", { className: "inbox__counter", text: `0 / ${COMMENT_MAX}`, attrs: { id: "reject-counter", "aria-live": "polite" } });
  const fieldError = el("p", { className: "form-field__error", attrs: { id: "reject-error" } });
  field.append(el("label", { text: "Motif du refus (obligatoire)", attrs: { for: "reject-comment" } }), textarea, counter, fieldError);

  // Only when the row has coverage alerts: one click fills the comment, the manager can still edit it.
  if (suggestion) {
    const suggestButton = el("button", { className: "btn", text: "Proposer un motif", attrs: { type: "button" } });
    suggestButton.addEventListener("click", () => {
      textarea.value = suggestion.slice(0, COMMENT_MAX);
      textarea.dispatchEvent(new Event("input")); // updates the counter like a real typing
      textarea.focus();
    });
    field.append(suggestButton);
  }

  const cancelButton = el("button", { className: "btn", text: "Annuler", attrs: { type: "button" } });
  const submitButton = el("button", { className: "btn btn--danger", text: "Refuser la demande", attrs: { type: "submit" } });
  const actions = el("div", { className: "dialog__actions" });
  actions.append(cancelButton, submitButton);

  form.append(el("p", { className: "dialog__message", text: `Refuser la demande de ${employeeName}`, attrs: { id: "reject-title" } }), field, actions);
  dialog.append(form);

  textarea.addEventListener("input", () => {
    counter.textContent = `${textarea.value.length} / ${COMMENT_MAX}`;
    fieldError.textContent = "";
  });
  cancelButton.addEventListener("click", () => dialog.close("cancel"));
  form.addEventListener("submit", (event) => {
    // Checked here too for a clear message; the server checks again (400).
    event.preventDefault(); // we close the dialog ourselves
    if (textarea.value.trim().length === 0) {
      fieldError.textContent = "Le motif est obligatoire.";
      textarea.focus();
      return;
    }
    dialog.close("confirm");
  });

  return new Promise<string | null>((resolve) => {
    dialog.addEventListener("close", () => {
      dialog.remove();
      resolve(dialog.returnValue === "confirm" ? textarea.value.trim() : null);
    });
    document.body.append(dialog);
    dialog.showModal();
    textarea.focus();
  });
}

/**
 * Suggested reject comment built from the coverage alerts the server sent. A fixed sentence, not AI.
 * null when the request has no alert (no suggestion button then).
 */
function suggestReason(days: CoverageDayDto[]): string | null {
  if (days.length === 0) return null;
  return `Effectif minimum de l'équipe non respecté : ${days.map(shortDay).join(", ")}. Merci de proposer d'autres dates.`;
}

/** "2027-07-28" -> "28/07 (3/4)" for the row banner. */
function shortDay(day: CoverageDayDto): string {
  return `${day.date.slice(8, 10)}/${day.date.slice(5, 7)} (${day.present}/${day.required})`;
}

/** "2027-07-28" -> "28/07/2027 : 3 présents sur 4 requis" for the confirm dialog. */
function longDay(day: CoverageDayDto): string {
  return `${formatDate(day.date)} : ${day.present} présents sur ${day.required} requis`;
}

/** "2027-08-09" or "2027-08-09T10:15:00" -> "09/08/2027", without new Date() (no time-zone shift). */
function formatDate(iso: string): string {
  const [year, month, day] = iso.slice(0, 10).split("-");
  return `${day}/${month}/${year}`;
}

start().catch((error: unknown) => {
  console.error(error);
});
