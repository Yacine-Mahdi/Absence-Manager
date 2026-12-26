import "../styles";
import "../styles/pages/users.css";
import { me } from "../api/auth";
import { api, ApiException, csrfToken } from "../api/client";
import { listTeams } from "../api/teams";
import type { Role, TeamDto, UserDto, UserUpdateRequest } from "../api/types";
import { createUser, deleteUser, listUsers, setUserActive, updateUser } from "../api/users";
import { confirmDialog } from "../components/confirm-dialog";
import { clearFormError, errorMessage, showFormError } from "../components/form-error";
import { showToast } from "../components/toast";
import { el } from "../dom";
import { renderShell } from "../layout/shell";

const roleLabels: Record<Role, string> = {
  EMPLOYEE: "Employé",
  MANAGER: "Responsable",
  HR: "Ressources humaines",
};
const numberFormat = new Intl.NumberFormat("fr-FR");

function button(text: string, className = "btn"): HTMLButtonElement {
  return el("button", { text, className, attrs: { type: "button" } });
}

async function start(app: HTMLElement): Promise<void> {
  const user = await me();
  if (user.role !== "HR") {
    location.replace("/access-denied.html");
    return;
  }

  const content = el("section");
  const header = el("div", { className: "users__header" });
  const add = button("Nouvel utilisateur", "btn btn--primary");
  const filter = teamSelect([], "Toutes les équipes");
  filter.id = "users-team-filter";
  const filterField = field("Équipe", filter);
  filterField.classList.add("users__filter");
  const tableArea = el("div", { attrs: { "aria-live": "polite" } });
  header.append(el("h1", { text: "Utilisateurs" }), add);
  content.append(header, filterField, tableArea);
  app.replaceChildren(renderShell({ user }, content));

  let teams: TeamDto[] = [];
  let users: UserDto[] = [];

  function renderTable(): void {
    const visible = filter.value === ""
      ? users
      : users.filter((entry) => String(entry.teamId) === filter.value);
    const teamNames = new Map(teams.map((team) => [team.id, team.name]));
    const wrapper = el("div", { className: "table__wrapper" });
    const table = el("table", { className: "table" });
    const headings = ["Nom", "Email", "Rôle", "Équipe", "Solde (jours)", "Ancienneté", "Actif", "Actions"];
    const head = table.createTHead().insertRow();
    for (const heading of headings) {
      head.append(el("th", {
        text: heading,
        className: "table__head-cell table__head-cell--sticky",
        attrs: { scope: "col" },
      }));
    }
    const body = table.createTBody();
    if (visible.length === 0) {
      const cell = body.insertRow().insertCell();
      cell.colSpan = headings.length;
      cell.className = "table__cell table__row--empty";
      cell.textContent = "Aucun utilisateur.";
    }

    for (const entry of visible) {
      const row = body.insertRow();
      const roleBadge = el("span", { className: "badge", text: roleLabels[entry.role] });
      const edit = button("Modifier");
      edit.addEventListener("click", () => openUserDialog(entry, teams, load));
      const remove = button("Supprimer", "btn btn--danger");
      remove.addEventListener("click", async () => {
        const confirmed = await confirmDialog(`Supprimer « ${entry.fullName} » ?`, {
          confirmLabel: "Supprimer",
        });
        if (!confirmed) return;

        remove.disabled = true;
        try {
          await deleteUser(entry.id);
          showToast("Utilisateur supprimé", "success");
          await load();
        } catch (error: unknown) {
          showToast(errorMessage(error), "error");
        } finally {
          remove.disabled = false;
        }
      });
      const activeToggle = el("button", {
        className: entry.active ? "users__toggle" : "users__toggle users__toggle--off",
        text: entry.active ? "Actif" : "Inactif",
        attrs: {
          type: "button",
          role: "switch",
          "aria-checked": String(entry.active),
          "aria-label": `Activer ou désactiver ${entry.fullName}`,
        },
      });
      activeToggle.addEventListener("click", async () => {
        const nextActive = !entry.active;
        const confirmed = await confirmDialog(
          nextActive
            ? `Réactiver « ${entry.fullName} » ?`
            : `Désactiver « ${entry.fullName} » ? Il ne pourra plus se connecter.`,
          { confirmLabel: nextActive ? "Réactiver" : "Désactiver" },
        );
        if (!confirmed) return;

        activeToggle.disabled = true;
        try {
          await setUserActive(entry.id, { active: nextActive });
          showToast(nextActive ? "Utilisateur réactivé" : "Utilisateur désactivé", "success");
          await load();
        } catch (error: unknown) {
          showToast(errorMessage(error), "error");
          activeToggle.disabled = false;
        }
      });
      const actions = el("div", { className: "users__actions" });
      actions.append(edit, remove);
      const teamName = entry.teamId === null ? "—" : teamNames.get(entry.teamId) ?? "Équipe inconnue";
      for (const value of [
        entry.fullName, entry.email, roleBadge, teamName,
        numberFormat.format(entry.paidLeaveBalance), `${entry.seniorityYears} an(s)`,
        activeToggle, actions,
      ]) {
        const cell = row.insertCell();
        cell.className = value === actions ? "table__cell table__cell--actions" : "table__cell";
        cell.append(value);
      }
    }

    wrapper.append(table);
    tableArea.replaceChildren(wrapper);
  }

  async function load(): Promise<void> {
    add.disabled = filter.disabled = true;
    tableArea.replaceChildren(el("p", { text: "Chargement…" }));
    try {
      // Login rotates the CSRF cookie. Fetch it before enabling writes on this page.
      [teams, users] = await Promise.all([
        listTeams(), listUsers(), csrfToken() ? Promise.resolve() : api<void>("/api/auth/csrf"),
      ]);
      const selectedTeam = filter.value;
      filter.replaceChildren(...teamSelect(teams, "Toutes les équipes").options);
      if (teams.some((team) => String(team.id) === selectedTeam)) filter.value = selectedTeam;
      add.disabled = filter.disabled = false;
      renderTable();
    } catch (error: unknown) {
      const retry = button("Réessayer");
      retry.addEventListener("click", () => void load());
      tableArea.replaceChildren(el("p", { text: errorMessage(error), attrs: { role: "alert" } }), retry);
    }
  }

  add.addEventListener("click", () => openUserDialog(null, teams, load));
  filter.addEventListener("change", renderTable);
  await load();
}

function teamSelect(teams: TeamDto[], placeholder: string): HTMLSelectElement {
  const select = el("select");
  select.append(el("option", { text: placeholder, attrs: { value: "" } }));
  for (const team of teams) {
    select.append(el("option", { text: team.name, attrs: { value: String(team.id) } }));
  }
  return select;
}

function field(label: string, control: HTMLInputElement | HTMLSelectElement): HTMLElement {
  const wrapper = el("div", { className: "form-field" });
  wrapper.append(el("label", { text: label, attrs: { for: control.id } }), control);
  return wrapper;
}

function openUserDialog(user: UserDto | null, teams: TeamDto[], onSaved: () => Promise<void>): void {
  const dialog = el("dialog", { attrs: { "aria-labelledby": "user-dialog-title" } });
  const form = el("form", { className: "users__form" });
  const title = el("h2", {
    text: user ? "Modifier l’utilisateur" : "Nouvel utilisateur",
    attrs: { id: "user-dialog-title" },
  });
  const name = el("input", { attrs: { id: "user-name", required: "", maxlength: "120" } });
  const email = el("input", {
    attrs: { id: "user-email", type: "email", required: "", maxlength: "150", "aria-describedby": "user-email-error" },
  });
  const emailError = el("p", {
    className: "form-field__error",
    attrs: { id: "user-email-error", "aria-live": "polite" },
  });
  const password = el("input", {
    attrs: { id: "user-password", type: "password", autocomplete: "new-password", minlength: "8" },
  });
  password.required = user === null;
  const role = el("select", { attrs: { id: "user-role" } });
  for (const [value, label] of Object.entries(roleLabels)) {
    role.append(el("option", { text: label, attrs: { value } }));
  }
  const team = teamSelect(teams, "Choisir une équipe");
  team.id = "user-team";
  const hireDate = el("input", { attrs: { id: "user-hire-date", type: "date", required: "" } });
  const balance = el("input", {
    attrs: { id: "user-balance", type: "number", required: "", min: "0", max: "9999.9", step: "0.5" },
  });
  const cancel = button("Annuler");
  const save = el("button", {
    text: "Enregistrer", className: "btn btn--primary", attrs: { type: "submit" },
  });

  name.value = user?.fullName ?? "";
  email.value = user?.email ?? "";
  role.value = user?.role ?? "EMPLOYEE";
  team.value = user?.teamId == null ? "" : String(user.teamId);
  hireDate.value = user?.hireDate ?? "";
  const originalBalance = user?.paidLeaveBalance ?? 0;
  balance.value = String(originalBalance);

  function syncTeam(): void {
    team.disabled = role.value === "HR";
    team.required = !team.disabled;
  }

  function syncBalanceStep(): void {
    // The API accepts tenths, so an existing balance can be kept when editing other fields.
    balance.step = balance.valueAsNumber === originalBalance && originalBalance % 0.5 !== 0 ? "any" : "0.5";
  }

  syncTeam();
  syncBalanceStep();

  const emailField = field("Email", email);
  emailField.append(emailError);
  const actions = el("div", { className: "users__form-actions" });
  actions.append(cancel, save);
  form.append(
    title, field("Nom complet", name), emailField,
    field(user ? "Nouveau mot de passe (laisser vide pour le conserver)" : "Mot de passe", password),
    field("Rôle", role), field("Équipe", team), field("Date d’embauche", hireDate),
    field("Solde de congés payés (jours)", balance), actions,
  );
  dialog.append(form);

  role.addEventListener("change", syncTeam);
  balance.addEventListener("input", syncBalanceStep);
  name.addEventListener("input", () => name.setCustomValidity(""));
  email.addEventListener("input", () => {
    emailError.textContent = "";
    email.removeAttribute("aria-invalid");
  });
  password.addEventListener("input", () => password.setCustomValidity(""));
  cancel.addEventListener("click", () => dialog.close());
  dialog.addEventListener("cancel", (event) => {
    if (save.disabled) event.preventDefault();
  });
  dialog.addEventListener("close", () => dialog.remove());

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    if (save.disabled) return;
    clearFormError(form);

    const fullName = name.value.trim();
    if (!fullName) {
      name.setCustomValidity("Saisissez un nom.");
      name.reportValidity();
      return;
    }
    const newPassword = password.value.trim() ? password.value : "";
    if ((!user && !newPassword) || new TextEncoder().encode(newPassword).length > 72) {
      password.setCustomValidity("Saisissez au moins 8 caractères et au maximum 72 octets.");
      password.reportValidity();
      return;
    }

    const selectedRole = role.value;
    if (selectedRole !== "HR" && selectedRole !== "EMPLOYEE" && selectedRole !== "MANAGER") return;
    const request: UserUpdateRequest = {
      fullName,
      email: email.value,
      role: selectedRole,
      teamId: selectedRole === "HR" ? null : Number(team.value),
      hireDate: hireDate.value,
      paidLeaveBalance: balance.valueAsNumber,
    };

    save.disabled = cancel.disabled = true;
    try {
      if (user) {
        if (!await confirmDialog(`Enregistrer les modifications de « ${user.fullName} » ?`, {
          confirmLabel: "Enregistrer",
        })) return;
        if (newPassword) request.password = newPassword;
        await updateUser(user.id, request);
      } else {
        await createUser({ ...request, password: newPassword });
      }
      dialog.close();
      showToast(user ? "Utilisateur modifié" : "Utilisateur créé", "success");
      await onSaved();
    } catch (error: unknown) {
      if (error instanceof ApiException && error.status === 409
          && error.body.message.toLowerCase().includes("email")) {
        emailError.textContent = "Cette adresse email est déjà utilisée.";
        email.setAttribute("aria-invalid", "true");
        email.focus();
      } else {
        showFormError(form, error);
      }
    } finally {
      save.disabled = cancel.disabled = false;
    }
  });

  document.body.append(dialog);
  dialog.showModal();
  name.focus();
}

const app = document.getElementById("app");
if (app) {
  start(app).catch((error: unknown) => {
    app.replaceChildren(el("p", { text: errorMessage(error), attrs: { role: "alert" } }));
  });
}
