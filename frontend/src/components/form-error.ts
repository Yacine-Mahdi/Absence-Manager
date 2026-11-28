import { ApiException } from "../api/client";
import { el } from "../dom";

const GENERIC_MESSAGE = "Une erreur inattendue est survenue. Réessayez.";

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
 * Shows the error of a failed submit at the top of the form.
 * Calling it again replaces the text (one error box per form, never a pile).
 *
 *   try { await saveTeam(data); } catch (e) { showFormError(form, e); }
 */
export function showFormError(form: HTMLFormElement, error: unknown): void {
  let box = form.querySelector<HTMLParagraphElement>(".form-error");
  if (!box) {
    // role="alert": screen readers announce the error as soon as it appears.
    box = el("p", { className: "form-error", attrs: { role: "alert" } });
    form.prepend(box);
  }
  box.textContent = errorMessage(error);

  // Keep the business rule code (NOTICE_PERIOD, CONSTRAINT...) for DevTools and tests.
  if (error instanceof ApiException && error.body.rule) box.dataset.rule = error.body.rule;
  else delete box.dataset.rule;
}

/** Removes the error box, e.g. before a new submit or when the dialog reopens. */
export function clearFormError(form: HTMLFormElement): void {
  form.querySelector(".form-error")?.remove();
}
