import { el } from "../dom";

export interface ConfirmDialogOptions {
  /** Text of the button that says "yes". Default: "Confirmer". */
  confirmLabel?: string;
  /** Text of the button that says "no". Default: "Annuler". */
  cancelLabel?: string;
  /** Optional lines shown as a list under the message (e.g. the days of a coverage alert). Added by S2-22. */
  details?: readonly string[];
}

// Each dialog gets its own id so aria-labelledby always points at the right message.
let dialogCount = 0;

/**
 * Asks a yes/no question in a modal dialog and resolves when the user answers.
 *
 *   if (await confirmDialog("Supprimer cette équipe ?")) { ... }
 *
 * Resolves `true` only for the confirm button. Cancel, Escape and closing the
 * dialog any other way resolve `false` (the safe answer).
 * Built on the native <dialog> + showModal(): the browser handles the backdrop,
 * the focus trap and the Escape key for us.
 */
export function confirmDialog(message: string, options: ConfirmDialogOptions = {}): Promise<boolean> {
  const messageId = `confirm-dialog-message-${++dialogCount}`;

  const dialog = el("dialog", { className: "dialog", attrs: { "aria-labelledby": messageId } });
  // `text` uses textContent: the message may contain user data, so it is always safe.
  const text = el("p", { className: "dialog__message", text: message, attrs: { id: messageId } });
  const actions = el("div", { className: "dialog__actions" });
  const wrapper = el("div", { className: "dialog__wrapper" });

  const cancelButton = el("button", {
    className: "btn",
    text: options.cancelLabel ?? "Annuler",
    attrs: { type: "button" },
  });
  // Focus starts on the SAFE button, so pressing Enter by reflex does not confirm.
  cancelButton.autofocus = true;

  const confirmButton = el("button", {
    className: "btn btn--primary",
    text: options.confirmLabel ?? "Confirmer",
    attrs: { type: "button" },
  });

  actions.append(cancelButton, confirmButton);
  wrapper.append(text);
  if (options.details && options.details.length > 0) {
    const list = el("ul", { className: "dialog__details" });
    for (const line of options.details) list.append(el("li", { text: line }));
    wrapper.append(list);
  }
  wrapper.append(actions);
  dialog.append(wrapper);

  cancelButton.addEventListener("click", () => dialog.close("cancel"));
  confirmButton.addEventListener("click", () => dialog.close("confirm"));

  return new Promise<boolean>((resolve) => {
    // "close" fires exactly once, whatever closed the dialog (buttons or Escape),
    // so the promise is resolved in one place only.
    dialog.addEventListener("close", () => {
      dialog.remove(); // do not leave hidden dialogs piling up in the page
      resolve(dialog.returnValue === "confirm");
    });

    document.body.append(dialog);
    dialog.showModal();
  });
}
