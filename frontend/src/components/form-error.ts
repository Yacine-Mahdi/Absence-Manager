import { ApiException } from "../api/client";
import { el } from "../dom";

const GENERIC_MESSAGE = "Une erreur inattendue est survenue. Réessayez.";

const RULE_FALLBACKS: Record<string, string> = {
  NOTICE_PERIOD: "Le délai de préavis requis pour ce type de congé n'est pas respecté.",
  MAX_DURATION: "La durée maximale autorisée pour ce type de congé est dépassée.",
  INSUFFICIENT_BALANCE: "Le solde de congés payés est insuffisant.",
  OVERLAP: "Cette demande chevauche une demande existante en attente ou approuvée.",
  MISSING_JUSTIFICATION: "Un justificatif est requis pour ce type d'absence.",
  MIN_COVERAGE: "L'effectif minimum de l'équipe n'est pas respecté sur la période demandée.",
  SELF_APPROVAL: "Un manager ne peut pas valider sa propre demande.",
};

/**
 * French sentence for a stored rule code, e.g. `LeaveRequestDto.rejectionRule` (added by S2-21).
 * Uses the same table as ruleMessage(), so each rule has ONE text. Unknown codes are shown as is.
 */
export function ruleLabel(code: string): string {
  return RULE_FALLBACKS[code] ?? `Règle non respectée : ${code}`;
}

/**
 * Turns anything caught in a `catch` into a sentence for the user.
 * `error` is `unknown` (never `any`): we narrow it with instanceof before reading it.
 * Also useful with toasts: showToast(errorMessage(e), "error").
 */
export function errorMessage(error: unknown): string {
  if (error instanceof ApiException) {
    if (error.status === 403) return "Vous n'avez pas le droit de faire cette action.";
    // The server message can be null (e.g. a ResponseStatusException without a reason).
    return error.body.message || GENERIC_MESSAGE;
  }
  // fetch() throws a TypeError when the server cannot be reached at all.
  if (error instanceof TypeError) return "Serveur injoignable. Vérifiez que le backend tourne.";
  return GENERIC_MESSAGE;
}

/**
 * Returns a French message for a business-rule error (422/409/403).
 * Priority: non-blank body.message, then first non-blank body.violations[].message,
 * then the fallback for body.rule, then errorMessage(error).
 */
export function ruleMessage(error: unknown): string {
  if (!(error instanceof ApiException)) return errorMessage(error);
  const body = error.body;
  if (typeof body.message === "string" && body.message.trim().length > 0) return body.message;

  const firstViolation = body.violations?.find(
    (violation) => typeof violation.message === "string" && violation.message.trim().length > 0,
  );
  if (firstViolation) return firstViolation.message;

  const rule = body.rule ?? undefined;
  const fallback = rule ? RULE_FALLBACKS[rule] : undefined;
  if (fallback) return fallback;

  return errorMessage(error);
}

function ensureFormErrorBox(form: HTMLFormElement): HTMLParagraphElement {
  let box = form.querySelector<HTMLParagraphElement>(".form-error");
  if (!box) {
    // role="alert": screen readers announce the error as soon as it appears.
    box = el("p", { className: "form-error", attrs: { role: "alert" } });
    form.prepend(box);
  }
  return box;
}

/**
 * Shows the error of a failed submit at the top of the form.
 * Calling it again replaces the text (one error box per form, never a pile).
 *
 *   try { await saveTeam(data); } catch (e) { showFormError(form, e); }
 */
export function showFormError(form: HTMLFormElement, error: unknown): void {
  const box = ensureFormErrorBox(form);
  box.textContent = errorMessage(error);

  // Keep the business rule code (NOTICE_PERIOD, CONSTRAINT...) for DevTools and tests.
  if (error instanceof ApiException && error.body.rule) box.dataset.rule = error.body.rule;
  else delete box.dataset.rule;
}

/** Shows a ready-to-display form-level message (used for composed rule messages). */
export function showFormErrorMessage(form: HTMLFormElement, message: string, rule?: string | null): void {
  const box = ensureFormErrorBox(form);
  box.textContent = message;
  if (rule) box.dataset.rule = rule;
  else delete box.dataset.rule;
}

/** Removes the error box, e.g. before a new submit or when the dialog reopens. */
export function clearFormError(form: HTMLFormElement): void {
  form.querySelector(".form-error")?.remove();
}
