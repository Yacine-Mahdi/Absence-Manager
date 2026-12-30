# Frontend components

Shared helpers for every page. Use them instead of writing your own version.
All of them set text with `textContent`, so they are safe with API and user data.

**See them live:** run `pnpm dev`, log in, open http://localhost:5173/demo.html (dev-only page, not in the nav or the production build; source: `frontend/demo.html` and `frontend/src/demo/`).

| Helper | File | Use it for |
|---|---|---|
| `el()` | `frontend/src/dom.ts` | creating any element without `innerHTML` |
| `renderShell()` | `frontend/src/layout/shell.ts` | the page frame (topbar + nav + content) of every page |
| `renderNavBar()` | `frontend/src/layout/nav-bar.ts` | the side navigation, links filtered by role, plus the notification bell (used by the shell) |
| `start()` / `stop()` (notification poller) | `frontend/src/notifications/poller.ts` | unread-notification polling every 30 s while the tab is visible, used by the bell (swappable for SSE in Sprint 3) |
| `confirmDialog()` | `frontend/src/components/confirm-dialog.ts` | "Are you sure?" before delete, logout... |
| `showToast()` | `frontend/src/components/toast.ts` | short success/error message after an action |
| `showFormError()`, `clearFormError()` | `frontend/src/components/form-error.ts` | server error shown at the top of a form |
| `errorMessage()` | `frontend/src/components/form-error.ts` | turn any caught error into a readable sentence |
| `ruleMessage()` | `frontend/src/components/form-error.ts` | French message for a business-rule error (422/409/403), using `rule`, `message`, `violations` |
| `ruleLabel()` | `frontend/src/components/form-error.ts` | French sentence for a stored rule code (`rejectionRule`) |
| `<status-badge>`, `statusLabel()` | `frontend/src/components/status-badge.ts` | a request status: colour AND French word |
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

## Notification bell (S2-23)

The bell is mounted automatically by `renderNavBar(role, currentPath)` inside `renderShell()`, so every page that uses the shell gets it without extra markup:

```ts
import { renderShell } from "../layout/shell";

app.replaceChildren(renderShell({ user }, content)); // includes nav + notification bell
```

The polling itself lives in `frontend/src/notifications/poller.ts`, isolated from the DOM:

```ts
import { start, stop } from "./notifications/poller";

start((unread) => console.log(`${unread.length} unread notification(s)`));
stop(); // Sprint 3 swaps the poller internals for SSE without changing the bell UI
```

### What the UI shows

- A `Notifications` toggle button in the side navigation (below the links) with an unread count badge and an accessible name such as `Notifications (2 non lues)` (`aria-expanded`, `aria-controls` included). Escape closes the panel and returns focus to the button.
- **The panel displays unread items only** — the exact result of `listNotifications(true)` (newest first, at most 50, sorted/capped by `api/notifications.ts`), with no extra request when opening the panel. Marking an item read removes it from the panel and updates the badge immediately; when nothing unread remains, the empty state `Aucune notification non lue` is shown and the badge reads `0`. The `<ul>` list is capped at `max-height: 20rem` with `overflow-y: auto` (header and `"Tout marquer comme lu"` stay visible above the scroll area); `[hidden]` elements (`__panel`, `__empty`) still set no `display`.
- French sentences are built from `type` and `payload` only, set with `textContent` via `el()` (never `innerHTML`, never `justificationRef`):
  - `REQUEST_RECEIVED`: `Nouvelle demande de Léa du 09/08 au 13/08` (`DD/MM` sliced from ISO dates, never `new Date("YYYY-MM-DD")`).
  - `DECISION_MADE`: `Votre demande a été approuvée` (`status` `"APPROVED"` or omitted) or `Votre demande a été refusée` (`status` `"REJECTED"`). The `REJECTED` sentence is an implementation choice — the spec only gives the approved example.
  - `REQUEST_CANCELLED`: `La demande de <employeeName> du DD/MM au DD/MM a été annulée` (wording chosen by S2-23; not specified verbatim in the plan).
  - Unknown runtime `type` strings fall back to `Demande du DD/MM au DD/MM`.

### Polling lifecycle (`notifications/poller.ts`)

- `start(onUnread)` is idempotent: calling it while already running is a no-op. It fetches immediately (when visible) and then every **30 s** with `setInterval` through `listNotifications(true)`. If the page loads in a hidden tab, it waits for the first `visibilitychange` to visible before fetching.
- Page Visibility API: when `document.visibilityState` becomes non-`visible`, the interval is cleared and **zero requests are started while hidden**. Returning to visible starts a fresh interval and refreshes immediately.
- No overlapping requests: an `inFlight` flag blocks concurrent `listNotifications` calls. A `refreshPending` flag ensures a refresh requested while one is still in flight (for example when returning to the tab during a slow request) runs as soon as that request settles.
- Stale-response guard: `onUnread(unread, requestedAt)` also receives `requestedAt` (`performance.now()` captured just before the fetch started; single-argument callbacks remain valid). The bell records `lastMutationAt = performance.now()` when `markNotificationRead` or `markAllNotificationsRead` succeeds and ignores poll callbacks with `requestedAt <= lastMutationAt` (`<=` errs on the safe side under timer-resolution clamping), so a GET started before a confirmed read never overwrites the updated list. Polls that started after the confirmed mutation still apply normally, and `renderedKey` focus preservation is unchanged.
- On `ApiException` with `status === 401`, the poller calls `stop()` (and `client.ts` already redirects to `/login.html`). Other errors (network, 5xx) are caught so there are no unhandled promise rejections; the last known count stays on screen and the next tick retries.
- `stop()` clears the interval, removes the `visibilitychange` listener and marks the session stopped so a late response from an in-flight request cannot update the UI. `start()` can be called again afterwards to start a clean session.

### Actions and navigation

- Clicking an item calls `markNotificationRead(item.id)` — the **notification ID**, never `payload.requestId` — then removes it locally, updates the badge and navigates with `window.location.assign`. Only fixed, code-owned URLs are used (never from `payload`, no invented query parameters).
- `Tout marquer comme lu` calls `markAllNotificationsRead()`, clears the panel and sets the count to `0`.
- Buttons disable and handlers guard in-flight state (`pendingIds`, `markingAll`) so double clicks never fire duplicate read/mark-all requests or race the counter. A failed action leaves items in place and shows `showToast(errorMessage(e), "error")`; on 401 the poller stops and `client.ts` handles the login redirect without an error toast (per the 401 rule above).

| Notification `type` | Role of viewer | Destination URL | Displays the target request? |
|---|---|---|---|
| `DECISION_MADE` | `EMPLOYEE`, `MANAGER` (requester) | `/employee/my-requests.html` | Yes, per S2-21 spec (`Mes demandes` lists the caller's own requests in all statuses). Today the page is still an empty shell until S2-21 lands. |
| `REQUEST_RECEIVED` | `MANAGER` (team manager), or `HR` if S2-12 notifies HR of a manager's request | `/manager/inbox.html` | For a `MANAGER`, yes once S2-22 is built (new requests are `PENDING` and the manager inbox lists team `PENDING` requests excluding own). For `HR`, yes only for manager requests (contract #6). |
| `REQUEST_CANCELLED` | `MANAGER` (team manager), or `HR` | `/manager/inbox.html` | **No — best-effort landing page only.** See limitation below. |

**Destination URLs are an interpretation, not a contract rule.** S2-23 only says *"goes to the right page"*; it does not name URLs, and no page reads `?requestId=` or `?status=`.

**Known limitation — `REQUEST_CANCELLED` cannot be displayed on any existing page.**
- The documented recipient of `REQUEST_CANCELLED` is the team manager (`docs/sprint-2.md` S2-11). The bell lands that user on `/manager/inbox.html`, which they are allowed to open.
- However, the manager inbox (S2-22, contract #6) lists **PENDING requests only by default** and S2-22 specifies no status filter UI and no `status`/`requestId` URL parameter handling. A cancelled request is `CANCELLED`, not `PENDING`, so **the cancelled request itself will not be displayed on arrival**. (`/employee/my-requests.html` only shows the viewer's own requests, and `/employee/team.html` only shows `APPROVED` absence days, which cancellation deletes.)
- Fixing that requires either an inbox status filter / query-parameter support in Frontend-2's files or a request-detail page and updated contract/spec. Both are outside S2-23 scope and file ownership (`docs/sprint-2.md` L78: *"Nobody edits the other's files"*), so S2-23 deliberately does not change them. The URL mapping and this limitation must be revisited if Frontend-2 or a future task adds such a view.
- Also note: the mock `REQUEST_CANCELLED` fixture uses `requestId: 201`, which is not present in `mockInbox` or `mockRequests` at all.

**Mock mode note (`VITE_MOCK=true`):** `listNotifications` mock fixtures are not filtered by recipient role — every role receives all fixtures. To avoid bouncing an `EMPLOYEE` to a forbidden `/manager/**` page in mock demos, the destination helper uses defensive fallbacks only: `EMPLOYEE` on `REQUEST_RECEIVED`/`REQUEST_CANCELLED` goes to `/employee/my-requests.html`, and `HR` on `DECISION_MADE` (which HR never legitimately receives) goes to `/`. These fallbacks are UX guards for mock data, not notification recipient rules.

## `ruleLabel(code)`: a stored rule code in French

`ruleLabel(request.rejectionRule)` gives "Le solde de congés payés est insuffisant.".
Same table as `ruleMessage()` (`RULE_FALLBACKS` in `form-error.ts`), so each rule has one text. Use it when you have
a code without an error, e.g. a REJECTED row of "Mes demandes". Unknown codes are shown as is.

## `<status-badge status="...">` and `statusLabel(status)`

```ts
cell.append(el("status-badge", { attrs: { status: request.status } }));   // "Approuvée" in green
filter.append(el("option", { text: statusLabel("PENDING"), attrs: { value: "PENDING" } }));  // "En attente"
```

- The badge always shows the French word next to the colour: colour alone is not accessible.
- Labels: PENDING "En attente", APPROVED "Approuvée", REJECTED "Refusée", CANCELLED "Annulée".
- Colours come from `.badge--<status>` in `components.css` (tokens only).

## `confirmDialog(message, { details })`: a list under the question

```ts
const ok = await confirmDialog("Approuver fera passer l'équipe sous l'effectif minimum :", {
  details: ["28/07/2027 : 3 présents sur 4 requis"],
  cancelLabel: "Annuler",
  confirmLabel: "Confirmer malgré l'alerte",
});
```

`details` (optional, added by S2-22) shows each line as a list item between the message and the buttons. Text only (textContent).

## `setNavCount(href, count)`: a count next to a nav link

`setNavCount("/manager/inbox.html", items.length)` shows the number next to "Validation"; `0` removes it.
Reuse the data you already loaded (no extra request). The count is a convenience; the page is the truth.
