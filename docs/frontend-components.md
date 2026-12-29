# Frontend components

Shared helpers for every page. Use them instead of writing your own version.
All of them set text with `textContent`, so they are safe with API and user data.

**See them live:** run `pnpm dev`, log in, open http://localhost:5173/demo.html (dev-only page, not in the nav or the production build; source: `frontend/demo.html` and `frontend/src/demo/`).

| Helper | File | Use it for |
|---|---|---|
| `el()` | `frontend/src/dom.ts` | creating any element without `innerHTML` |
| `renderShell()` | `frontend/src/layout/shell.ts` | the page frame (topbar + nav + content) of every page |
| `renderNavBar()` | `frontend/src/layout/nav-bar.ts` | the side navigation, links filtered by role (used by the shell) |
| `confirmDialog()` | `frontend/src/components/confirm-dialog.ts` | "Are you sure?" before delete, logout... |
| `showToast()` | `frontend/src/components/toast.ts` | short success/error message after an action |
| `showFormError()`, `clearFormError()` | `frontend/src/components/form-error.ts` | server error shown at the top of a form |
| `errorMessage()` | `frontend/src/components/form-error.ts` | turn any caught error into a readable sentence |
| `ruleMessage()` | `frontend/src/components/form-error.ts` | French message for a business-rule error (422/409/403), using `rule`, `message`, `violations` |
| `showFormErrorMessage()` | `frontend/src/components/form-error.ts` | show an already-built message in the shared form error box |
| `.table` classes | `frontend/src/styles/components.css` | every data table (Teams, Users, Holidays...) |

When you add a shared component, add a row and an example here in the same PR.

---

## `el(tag, options)`: create an element

```ts
import { el } from "../dom";

const title = el("h1", { text: "Équipes" });
const save = el("button", { className: "btn btn--primary", text: "Enregistrer", attrs: { type: "submit" } });
const email = el("input", { className: "form-field__input", attrs: { type: "email", name: "email", required: "" } });

// The result is typed (HTMLButtonElement, HTMLInputElement...): set properties and events afterwards.
save.disabled = true;
save.addEventListener("click", onSave);

// API data goes in `text`, never in a string of HTML.
const cell = el("td", { text: team.name });
```

- Every option is optional: `el("div")` works.
- Boolean attributes (`required`, `disabled`) take an empty string: `{ required: "" }`.
- **Security rule:** never put API/user data in `href` or `src` (a `javascript:` URL runs code).
  `on...` attributes (`onclick`) are refused: use `addEventListener`.
- Typos in `attrs` names (`tpye`) are not caught by TypeScript. Check the page in the browser.

## `confirmDialog(message, options?)`: ask yes or no

```ts
import { confirmDialog } from "../components/confirm-dialog";

if (await confirmDialog(`Supprimer l'équipe « ${team.name} » ?`, { confirmLabel: "Supprimer" })) {
  await deleteTeam(team.id);
}
```

- Resolves `true` only when the confirm button is clicked. Cancel and Escape resolve `false`.
- Focus starts on Cancel, so a reflex Enter never confirms.
- Options: `confirmLabel` (default "Confirmer"), `cancelLabel` (default "Annuler").
- Used by: the logout button (`frontend/src/layout/shell.ts`).

## `showToast(message, kind?)`: short message after an action

```ts
import { showToast } from "../components/toast";
import { errorMessage } from "../components/form-error";

try {
  await deleteTeam(team.id);
  showToast("Équipe supprimée", "success");
} catch (e) {
  showToast(errorMessage(e), "error"); // e.g. 409 "still in use"
}
```

- `kind`: `"success"`, `"error"` or `"info"` (default). It only changes the colored left border.
- Removed after 4 seconds. At most 3 are visible: the oldest goes first.
- Read by screen readers (`aria-live="polite"`). The area is created on the first call, nothing to add in the HTML.
- Use it for the result of an action (saved, deleted). For an error the user must fix in a form, use `showFormError`.

## `showFormError(form, error)`: error of a failed submit

```ts
import { clearFormError, showFormError } from "../components/form-error";

form.addEventListener("submit", async (event) => {
  event.preventDefault();
  clearFormError(form);               // remove the error of the previous try
  try {
    await createTeam(readForm(form));
    dialog.close();
    showToast("Équipe créée", "success");
  } catch (e) {
    showFormError(form, e);           // shown at the top of the form
  }
});
```

- `error` is whatever your `catch` received (`unknown`). The helper finds the message for you:

  | Caught error | Text shown |
  |---|---|
  | `ApiException` with a message | the server message (`error.body.message`) |
  | `ApiException` 403 | "Vous n'avez pas le droit de faire cette action." |
  | `ApiException` without a message | "Une erreur inattendue est survenue. Réessayez." |
  | `TypeError` (server unreachable) | "Serveur injoignable. Vérifiez que le backend tourne." |
  | anything else | the generic message |

- One box per form: calling it again replaces the text. `clearFormError(form)` removes it.
- The rule code (`NOTICE_PERIOD`, `CONSTRAINT`...) is kept in `data-rule` on the box, visible in DevTools.
- `errorMessage(e)` is the same logic without the box: use it with `showToast`.
- A message under one field (e.g. duplicate email in S1-17): set the text of that field's
  `.form-field__error` yourself with `textContent`.
- 401 is not shown: `client.ts` already sends the user to the login page.

## `ruleMessage(error)` and `showFormErrorMessage(form, message, rule?)`: business-rule errors

```ts
import { ApiException } from "../api/client";
import { ruleMessage, showFormErrorMessage } from "../components/form-error";

try {
  await createRequest(payload);
} catch (e) {
  if (e instanceof ApiException && e.status === 422) {
    const refusal = ruleMessage(e).trim();
    const refusalSentence = /[.!?]$/.test(refusal) ? refusal : `${refusal}.`;
    // e.g. "Solde insuffisant : 5 jours disponibles, 9 demandés. La demande refusée est enregistrée dans Mes demandes."
    showFormErrorMessage(form, `${refusalSentence} La demande refusée est enregistrée dans Mes demandes.`, e.body.rule ?? null);
  } else {
    showFormError(form, e);
  }
}
```

- `ruleMessage(error)` takes `unknown` and narrows with `instanceof ApiException`; non-API errors fall back to `errorMessage(error)`.
- Order: non-blank backend `body.message` (whitespace-only ignored) first, then the first non-blank `body.violations[].message`,
  then a French fallback for `NOTICE_PERIOD`, `MAX_DURATION`, `INSUFFICIENT_BALANCE`, `OVERLAP`, `MISSING_JUSTIFICATION`,
  `MIN_COVERAGE` and `SELF_APPROVAL`, then `errorMessage(error)` (French 403 / network message, else the generic sentence).
- Unlike `errorMessage(error)` (which replaces every 403 with "Vous n'avez pas le droit de faire cette action."), `ruleMessage`
  keeps the server's `message` on 403 so `SELF_APPROVAL` shows "Un manager ne peut pas valider sa propre demande".
- Pages never parse `ApiException.body` themselves to build a message: use `ruleMessage(e)` and pass the result to
  `showFormErrorMessage(form, text, rule)` (or `showFormError(form, e)` for non-rule errors).
- `showFormErrorMessage` writes text with `textContent` into the same single `.form-error` box (`role="alert"`, `data-rule` set/cleared),
  so pages never build their own error markup or parse `ApiException.body` for display.

## Table classes

```ts
const wrapper = el("div", { className: "table__wrapper" });   // scrolls; needed for the sticky header
const table = el("table", { className: "table" });
const headRow = el("tr");
for (const label of ["Nom", "Effectif minimum", "Actions"]) {
  headRow.append(el("th", { className: "table__head-cell table__head-cell--sticky", text: label, attrs: { scope: "col" } }));
}
table.createTHead().append(headRow);

const body = table.createTBody();
for (const team of teams) {
  const row = el("tr");
  row.append(
    el("td", { className: "table__cell", text: team.name }),
    el("td", { className: "table__cell", text: String(team.minStaff) }),
    el("td", { className: "table__cell table__cell--actions" }), // put the edit/delete buttons here
  );
  body.append(row);
}
wrapper.append(table);
```

| Class | Put it on | Effect |
|---|---|---|
| `.table__wrapper` | a `<div>` around the table | border, rounded corners, scrolls when the table is long or wide |
| `.table` | `<table>` | full width, collapsed borders |
| `.table__head-cell` | each `<th>` | muted bold header text, bottom border |
| `.table__head-cell--sticky` | each `<th>` (with the class above) | header stays visible while the wrapper scrolls |
| `.table__cell` | each `<td>` | padding, row separator |
| `.table__cell--actions` | the `<td>` holding the buttons | right-aligned, no line break |
| `.table__row--empty` | the `<tr>` of "Aucune équipe" | muted, centered (use `colspan` on its cell) |

- Why `.table__head-cell--sticky` and not `.table--sticky-header`: a modifier on `<table>` would need the
  selector `.table--sticky-header th`, which breaks our "one class per selector" rule. So the modifier goes on the cells.
- Add `scope="col"` on header cells: screen readers then announce the column name for each cell.
