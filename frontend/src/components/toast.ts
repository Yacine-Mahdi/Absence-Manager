import { el } from "../dom";

export type ToastKind = "success" | "error" | "info";

const DISPLAY_MS = 4000; // how long a toast stays on screen
const MAX_TOASTS = 3; // older toasts are removed first, so they never pile up

let toastArea: HTMLElement | null = null;

/**
 * Shows a short message in the bottom-right corner, removed after a few seconds.
 *
 *   showToast("Équipe enregistrée", "success");
 *
 * The message is set with textContent, so API/user data is safe here.
 */
export function showToast(message: string, kind: ToastKind = "info"): void {
  const toast = el("div", { className: `toast toast--${kind}`, text: message });

if (toastArea?.isConnected) {
    const area = toastArea;
    requestAnimationFrame(() => addToast(area, toast));
    return;
  }

  // First toast of the page: create the live region once and reuse it afterwards.
  // aria-live="polite": screen readers read new toasts when the user is idle.
  const area = el("div", { className: "toast-area", attrs: { "aria-live": "polite", role: "status" } });
  document.body.append(area);
  toastArea = area;
  // Screen readers may miss text added in the same instant as the live region itself:
  // wait one frame so the region exists before the first message arrives.
  requestAnimationFrame(() => addToast(area, toast));
}

function addToast(area: HTMLElement, toast: HTMLElement): void {
  area.append(toast);
  while (area.children.length > MAX_TOASTS) area.firstElementChild?.remove();
  setTimeout(() => toast.remove(), DISPLAY_MS);
}
