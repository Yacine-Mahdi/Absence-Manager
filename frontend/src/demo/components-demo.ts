// Dev-only page script for demo.html: fake content to SEE the shared components (S1-15).
// Not linked in the nav and not part of the production build (see the comment in demo.html).
// To remove the demo later: delete demo.html and this folder.
import "../styles";
import "../components/status-badge";
import { me } from "../api/auth";
import { ApiException } from "../api/client";
import { renderShell } from "../layout/shell";
import { confirmDialog } from "../components/confirm-dialog";
import { clearFormError, showFormError } from "../components/form-error";
import { showToast, type ToastKind } from "../components/toast";
import { el } from "../dom";

/** Finds a `data-ref="name"` element, or fails loudly if the template changed. */
function ref<T extends HTMLElement>(root: ParentNode, name: string): T {
  const found = root.querySelector<T>(`[data-ref="${name}"]`);
  if (!found) throw new Error(`components demo: data-ref="${name}" missing in demo.html`);
  return found;
}

// What the fake "server" throws for each option of the <select>.
const fakeErrors: Record<string, () => unknown> = {
  conflict: () => new ApiException(409, { rule: "CONSTRAINT", message: "Duplicate value or the item is still in use" }),
  validation: () => new ApiException(400, { rule: "VALIDATION", message: "name: must not be blank" }),
  forbidden: () => new ApiException(403, { message: "Forbidden" }),
  empty: () => new ApiException(500, { message: "" }),
  network: () => new TypeError("Failed to fetch"),
};

function renderComponentsDemo(): HTMLElement {
  const template = document.querySelector<HTMLTemplateElement>("#components-demo");
  if (!template) throw new Error("demo.html: <template id='components-demo'> missing");

  const demo = el("section");
  demo.append(template.content.cloneNode(true)); // static markup from index.html

  // Toasts
  for (const button of demo.querySelectorAll<HTMLButtonElement>("[data-toast]")) {
    const kind = button.dataset.toast as ToastKind;
    button.addEventListener("click", () => showToast(`Toast « ${kind} »`, kind));
  }
  ref(demo, "toast-burst").addEventListener("click", () => {
    for (let i = 1; i <= 5; i++) showToast(`Toast n° ${i}`, "info");
  });

  // Confirm dialog
  ref(demo, "confirm").addEventListener("click", async () => {
    const yes = await confirmDialog("Supprimer l'équipe « Support » ?", { confirmLabel: "Supprimer" });
    showToast(yes ? "Confirmé (rien n'a été supprimé)" : "Annulé", yes ? "success" : "info");
  });

  // Form error
  const form = ref<HTMLFormElement>(demo, "form");
  const nameError = ref<HTMLParagraphElement>(demo, "name-error");
  form.addEventListener("submit", (event) => {
    event.preventDefault();
    clearFormError(form);
    nameError.textContent = "";

    const choice = String(new FormData(form).get("error"));
    if (choice === "ok") return showToast("Équipe enregistrée", "success");
    if (choice === "field") {
      nameError.textContent = "Ce nom existe déjà."; // field-level message, set by the page itself
      return;
    }
    showFormError(form, fakeErrors[choice]?.());
  });
  ref(demo, "clear").addEventListener("click", () => {
    clearFormError(form);
    nameError.textContent = "";
  });

  // Table: enough rows to scroll inside .table__wrapper and see the sticky header.
  // Rows use el() + text: this is how API data must be inserted.
  const rows = ref<HTMLTableSectionElement>(demo, "rows");
  const statuses = ["APPROVED", "PENDING", "REJECTED", "CANCELLED"];
  for (let i = 1; i <= 25; i++) {
    const badge = el("status-badge", { attrs: { status: statuses[i % statuses.length] ?? "PENDING" } });
    const actions = el("td", { className: "table__cell table__cell--actions" });
    actions.append(
      el("button", { className: "btn", text: "Modifier", attrs: { type: "button" } }),
      el("button", { className: "btn btn--danger", text: "Supprimer", attrs: { type: "button" } }),
    );
    const statusCell = el("td", { className: "table__cell" });
    statusCell.append(badge);

    const row = el("tr");
    row.append(
      el("td", { className: "table__cell", text: `Équipe ${i}` }),
      el("td", { className: "table__cell", text: String(i % 6) }),
      statusCell,
      actions,
    );
    rows.append(row);
  }

  return demo;
}

async function start() {
  const app = document.getElementById("app");
  if (!app) return;
  const user = await me(); // not logged in -> client.ts sends you to the login page
  app.replaceChildren(renderShell({ user }, renderComponentsDemo()));
}

start().catch((e) => console.error(e));
