import "../styles";
import "../styles/pages/teams.css";
import { ApiException } from "../api/client";
import { createTeam, deleteTeam, listTeams, updateTeam } from "../api/teams";
import type { TeamDto, TeamRequest } from "../api/types";
import { requireRole } from "../auth/session";
import { confirmDialog } from "../components/confirm-dialog";
import { clearFormError, errorMessage, showFormError } from "../components/form-error";
import { showToast } from "../components/toast";
import { el } from "../dom";
import { renderShell } from "../layout/shell";

let dialogCount = 0;

async function start(): Promise<void> {
  const app = document.getElementById("app");
  if (!app) return;

  const user = await requireRole(["HR"]);
  if (!user) return;

  const content = el("section");
  const tableArea = el("div");

  const newButton = el("button", {
    className: "btn btn--primary",
    text: "Nouvelle équipe",
    attrs: { type: "button" },
  });
  newButton.addEventListener("click", () => openTeamDialog(null, () => loadTeams(tableArea)));

  const header = el("div", { className: "teams__header" });
  header.append(el("h1", { className: "teams__title", text: "Équipes" }), newButton);

  content.append(header, tableArea);
  app.replaceChildren(renderShell({ user }, content));

  await loadTeams(tableArea);
}

async function loadTeams(tableArea: HTMLElement): Promise<void> {
  tableArea.replaceChildren(el("p", { text: "Chargement…" }));

  try {
    const teams = await listTeams();
    tableArea.replaceChildren(teamsTable(teams, tableArea));
  } catch (error: unknown) {
    tableArea.replaceChildren(
      errorState(error, () => {
        void loadTeams(tableArea);
      }),
    );
  }
}

function teamsTable(teams: TeamDto[], tableArea: HTMLElement): HTMLElement {
  const wrapper = el("div", { className: "table__wrapper" });
  const table = el("table", { className: "table" });

  const headRow = el("tr");
  for (const label of ["Nom", "Effectif minimum", "Actions"]) {
    headRow.append(
      el("th", {
        className: "table__head-cell table__head-cell--sticky",
        text: label,
        attrs: { scope: "col" },
      }),
    );
  }
  table.createTHead().append(headRow);

  const body = table.createTBody();
  if (teams.length === 0) {
    const row = el("tr", { className: "table__row--empty" });
    row.append(
      el("td", {
        className: "table__cell",
        text: "Aucune équipe pour le moment.",
        attrs: { colspan: "3" },
      }),
    );
    body.append(row);
  } else {
    for (const team of teams) body.append(teamRow(team, tableArea));
  }

  wrapper.append(table);
  return wrapper;
}

function teamRow(team: TeamDto, tableArea: HTMLElement): HTMLTableRowElement {
  const editButton = el("button", {
    className: "btn",
    text: "Modifier",
    attrs: { type: "button" },
  });
  editButton.addEventListener("click", () => openTeamDialog(team, () => loadTeams(tableArea)));

  const deleteButton = el("button", {
    className: "btn btn--danger",
    text: "Supprimer",
    attrs: { type: "button" },
  });
  deleteButton.addEventListener("click", () => {
    void removeTeam(team, tableArea);
  });

  const actions = el("div", { className: "teams__actions" });
  actions.append(editButton, deleteButton);

  const actionsCell = el("td", { className: "table__cell table__cell--actions" });
  actionsCell.append(actions);

  const row = el("tr");
  row.append(
    el("td", { className: "table__cell", text: team.name }),
    el("td", { className: "table__cell", text: String(team.minStaff) }),
    actionsCell,
  );
  return row;
}

async function removeTeam(team: TeamDto, tableArea: HTMLElement): Promise<void> {
  const confirmed = await confirmDialog(`Supprimer l'équipe « ${team.name} » ?`, {
    confirmLabel: "Supprimer",
  });
  if (!confirmed) return;

  try {
    await deleteTeam(team.id);
    showToast("Équipe supprimée", "success");
    await loadTeams(tableArea);
  } catch (error: unknown) {
    if (error instanceof ApiException && error.status === 409) {
      showToast(
        "Impossible de supprimer cette équipe : des utilisateurs y sont encore rattachés.",
        "error",
      );
      return;
    }
    showToast(errorMessage(error), "error");
  }
}

function errorState(error: unknown, onRetry: () => void): HTMLElement {
  const message = el("p", {
    className: "teams__error-message",
    text: errorMessage(error),
    attrs: { role: "alert" },
  });
  const retryButton = el("button", { className: "btn", text: "Réessayer", attrs: { type: "button" } });
  retryButton.addEventListener("click", onRetry);

  const wrapper = el("div", { className: "teams__error" });
  wrapper.append(message, retryButton);
  return wrapper;
}

function openTeamDialog(team: TeamDto | null, onSaved: () => Promise<void>): void {
  const id = ++dialogCount;
  const titleId = `team-dialog-title-${id}`;
  const nameId = `team-name-${id}`;
  const minStaffId = `team-min-staff-${id}`;
  const nameErrorId = `team-name-error-${id}`;
  const minStaffErrorId = `team-min-staff-error-${id}`;

  const dialog = el("dialog", { className: "dialog", attrs: { "aria-labelledby": titleId } });
  const form = el("form", { className: "teams__form", attrs: { novalidate: "" } });

  const title = el("h2", {
    className: "teams__form-title",
    text: team ? "Modifier l'équipe" : "Nouvelle équipe",
    attrs: { id: titleId },
  });

  const nameInput = el("input", {
    attrs: {
      id: nameId,
      name: "name",
      required: "",
      autocomplete: "off",
      "aria-describedby": nameErrorId,
    },
  });
  nameInput.value = team?.name ?? "";
  const nameError = el("p", { className: "form-field__error", attrs: { id: nameErrorId } });
  const nameField = el("div", { className: "form-field" });
  nameField.append(el("label", { text: "Nom", attrs: { for: nameId } }), nameInput, nameError);

  const minStaffInput = el("input", {
    attrs: {
      id: minStaffId,
      name: "minStaff",
      type: "number",
      min: "0",
      step: "1",
      required: "",
      "aria-describedby": minStaffErrorId,
    },
  });
  minStaffInput.value = String(team?.minStaff ?? 0);
  const minStaffError = el("p", { className: "form-field__error", attrs: { id: minStaffErrorId } });
  const minStaffField = el("div", { className: "form-field" });
  minStaffField.append(
    el("label", { text: "Effectif minimum", attrs: { for: minStaffId } }),
    minStaffInput,
    minStaffError,
  );

  const cancelButton = el("button", {
    className: "btn",
    text: "Annuler",
    attrs: { type: "button" },
  });
  const submitButton = el("button", {
    className: "btn btn--primary",
    text: "Enregistrer",
    attrs: { type: "submit" },
  });
  const actions = el("div", { className: "teams__form-actions" });
  actions.append(cancelButton, submitButton);

  form.append(title, nameField, minStaffField, actions);
  dialog.append(form);

  cancelButton.addEventListener("click", () => dialog.close("cancel"));
  nameInput.addEventListener("input", () => clearFieldError(nameInput, nameError));
  minStaffInput.addEventListener("input", () => clearFieldError(minStaffInput, minStaffError));

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    clearFormError(form);
    clearFieldError(nameInput, nameError);
    clearFieldError(minStaffInput, minStaffError);

    const name = nameInput.value.trim();
    const minStaffText = minStaffInput.value.trim();
    const minStaff = Number(minStaffText);
    let valid = true;

    if (name === "") {
      setFieldError(nameInput, nameError, "Le nom est obligatoire.");
      valid = false;
    }
    if (minStaffText === "" || !Number.isInteger(minStaff) || minStaff < 0) {
      setFieldError(
        minStaffInput,
        minStaffError,
        "L'effectif minimum doit être un nombre entier supérieur ou égal à 0.",
      );
      valid = false;
    }
    if (!valid) return;

    await saveTeam({ name, minStaff }, team, form, submitButton, dialog, onSaved);
  });

  dialog.addEventListener("close", () => dialog.remove());
  document.body.append(dialog);
  dialog.showModal();
  nameInput.focus();
}

async function saveTeam(
  request: TeamRequest,
  team: TeamDto | null,
  form: HTMLFormElement,
  submitButton: HTMLButtonElement,
  dialog: HTMLDialogElement,
  onSaved: () => Promise<void>,
): Promise<void> {
  submitButton.disabled = true;
  try {
    if (team) await updateTeam(team.id, request);
    else await createTeam(request);

    dialog.close("saved");
    showToast(team ? "Équipe modifiée" : "Équipe créée", "success");
    await onSaved();
  } catch (error: unknown) {
    showFormError(form, error);
  } finally {
    submitButton.disabled = false;
  }
}

function setFieldError(input: HTMLInputElement, error: HTMLElement, message: string): void {
  error.textContent = message;
  input.setAttribute("aria-invalid", "true");
}

function clearFieldError(input: HTMLInputElement, error: HTMLElement): void {
  error.textContent = "";
  input.removeAttribute("aria-invalid");
}

start().catch((error: unknown) => {
  console.error(error);
});
