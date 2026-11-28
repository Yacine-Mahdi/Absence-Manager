import "../styles";
import "../styles/pages/holidays.css";
import { ApiException } from "../api/client";
import {
  createHoliday,
  deleteHoliday,
  listHolidays,
  updateHoliday,
} from "../api/holidays";
import type { HolidayDto } from "../api/types";
import { requireRole } from "../auth/session";
import { confirmDialog } from "../components/confirm-dialog";
import { clearFormError, errorMessage, showFormError } from "../components/form-error";
import { showToast } from "../components/toast";
import { el } from "../dom";
import { renderShell } from "../layout/shell";

const dateFormatter = new Intl.DateTimeFormat("fr-FR", {
  day: "2-digit",
  month: "2-digit",
  year: "numeric",
});
const weekdayFormatter = new Intl.DateTimeFormat("fr-FR", { weekday: "long" });

const CURRENT_YEAR = new Date().getFullYear();
let dialogCount = 0;

async function start(): Promise<void> {
  const app = document.getElementById("app");
  if (!app) return;

  const user = await requireRole(["HR"]);
  if (!user) return;

  const content = el("section", { className: "holidays" });
  const tableArea = el("div", { className: "holidays__table" });

  const yearSelect = el("select", {
    attrs: { id: "holiday-year", name: "year" },
  });
  for (let year = CURRENT_YEAR - 2; year <= CURRENT_YEAR + 5; year++) {
    yearSelect.append(
      el("option", {
        text: String(year),
        attrs: { value: String(year) },
      }),
    );
  }
  yearSelect.value = String(CURRENT_YEAR);

  const yearField = el("div", { className: "form-field holidays__year" });
  yearField.append(
    el("label", { text: "Année", attrs: { for: "holiday-year" } }),
    yearSelect,
  );

  const newButton = el("button", {
    className: "btn btn--primary",
    text: "Nouveau jour férié",
    attrs: { type: "button" },
  });
  newButton.addEventListener("click", () => {
    openHolidayDialog(null, tableArea, yearSelect);
  });

  const controls = el("div", { className: "holidays__controls" });
  controls.append(yearField, newButton);

  const header = el("div", { className: "holidays__header" });
  header.append(el("h1", { className: "holidays__title", text: "Jours fériés" }), controls);

  content.append(header, tableArea);
  app.replaceChildren(renderShell({ user, currentPath: "/hr/holidays.html" }, content));

  yearSelect.addEventListener("change", () => {
    void loadHolidays(tableArea, yearSelect);
  });

  await loadHolidays(tableArea, yearSelect);
}

async function loadHolidays(
  tableArea: HTMLElement,
  yearSelect: HTMLSelectElement,
): Promise<void> {
  const year = Number(yearSelect.value);
  tableArea.replaceChildren(el("p", { className: "holidays__loading", text: "Chargement…" }));

  try {
    const holidays = await listHolidays(year);
    const sorted = [...holidays].sort((a, b) => a.date.localeCompare(b.date));
    tableArea.replaceChildren(holidaysTable(sorted, year, tableArea, yearSelect));
  } catch (error: unknown) {
    tableArea.replaceChildren(
      errorState(error, () => {
        void loadHolidays(tableArea, yearSelect);
      }),
    );
  }
}

function holidaysTable(
  holidays: HolidayDto[],
  year: number,
  tableArea: HTMLElement,
  yearSelect: HTMLSelectElement,
): HTMLElement {
  const wrapper = el("div", { className: "table__wrapper" });
  const table = el("table", { className: "table" });

  const headRow = el("tr");
  for (const label of ["Date", "Jour", "Libellé", "Actions"]) {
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
  if (holidays.length === 0) {
    const row = el("tr", { className: "table__row--empty" });
    row.append(
      el("td", {
        className: "table__cell",
        text: `Aucun jour férié pour ${year}.`,
        attrs: { colspan: "4" },
      }),
    );
    body.append(row);
  } else {
    for (const holiday of holidays) {
      body.append(holidayRow(holiday, tableArea, yearSelect));
    }
  }

  wrapper.append(table);
  return wrapper;
}

function holidayRow(
  holiday: HolidayDto,
  tableArea: HTMLElement,
  yearSelect: HTMLSelectElement,
): HTMLTableRowElement {
  const date = parseIsoDate(holiday.date);

  const editButton = el("button", {
    className: "btn",
    text: "Modifier",
    attrs: { type: "button" },
  });
  editButton.addEventListener("click", () => {
    openHolidayDialog(holiday, tableArea, yearSelect);
  });

  const deleteButton = el("button", {
    className: "btn btn--danger",
    text: "Supprimer",
    attrs: { type: "button" },
  });
  deleteButton.addEventListener("click", () => {
    void removeHoliday(holiday, tableArea, yearSelect);
  });

  const actions = el("div", { className: "holidays__actions" });
  actions.append(editButton, deleteButton);

  const actionsCell = el("td", { className: "table__cell table__cell--actions" });
  actionsCell.append(actions);

  const row = el("tr");
  row.append(
    el("td", {
      className: "table__cell holidays__date",
      text: displayDate(holiday.date),
    }),
    el("td", {
      className: "table__cell holidays__weekday",
      text: date ? capitalize(weekdayFormatter.format(date)) : "—",
    }),
    el("td", { className: "table__cell", text: holiday.label }),
    actionsCell,
  );
  return row;
}

async function removeHoliday(
  holiday: HolidayDto,
  tableArea: HTMLElement,
  yearSelect: HTMLSelectElement,
): Promise<void> {
  const confirmed = await confirmDialog(
    `Supprimer le jour férié « ${holiday.label} » (${displayDate(holiday.date)}) ?`,
    { confirmLabel: "Supprimer" },
  );
  if (!confirmed) return;

  try {
    await deleteHoliday(holiday.date);
    showToast("Jour férié supprimé", "success");
    await loadHolidays(tableArea, yearSelect);
  } catch (error: unknown) {
    if (error instanceof ApiException && error.status === 404) {
      showToast("Ce jour férié n'existe plus.", "error");
      await loadHolidays(tableArea, yearSelect);
      return;
    }
    showToast(errorMessage(error), "error");
  }
}

function displayDate(iso: string): string {
  const date = parseIsoDate(iso);
  return date ? dateFormatter.format(date) : iso;
}

function openHolidayDialog(
  holiday: HolidayDto | null,
  tableArea: HTMLElement,
  yearSelect: HTMLSelectElement,
): void {
  const id = ++dialogCount;
  const titleId = `holiday-dialog-title-${id}`;
  const dateId = `holiday-date-${id}`;
  const labelId = `holiday-label-${id}`;
  const dateErrorId = `holiday-date-error-${id}`;
  const labelErrorId = `holiday-label-error-${id}`;
  const hintId = `holiday-weekend-hint-${id}`;

  const selectedYear = Number(yearSelect.value);

  const dialog = el("dialog", { className: "dialog", attrs: { "aria-labelledby": titleId } });
  const form = el("form", { className: "holidays__form", attrs: { novalidate: "" } });

  const title = el("h2", {
    className: "holidays__form-title",
    text: holiday ? "Modifier le jour férié" : "Nouveau jour férié",
    attrs: { id: titleId },
  });

  const dateInput = el("input", {
    attrs: {
      id: dateId,
      name: "date",
      type: "date",
      required: "",
      "aria-describedby": `${dateErrorId} ${hintId}`,
    },
  });
  dateInput.value = holiday?.date ?? defaultDate(selectedYear);
  if (holiday) dateInput.disabled = true;

  const dateError = el("p", { className: "form-field__error", attrs: { id: dateErrorId } });
  const weekendHint = el("p", {
    className: "holidays__hint",
    attrs: { id: hintId, "aria-live": "polite" },
  });

  const dateField = el("div", { className: "form-field" });
  dateField.append(
    el("label", { text: "Date", attrs: { for: dateId } }),
    dateInput,
    dateError,
    weekendHint,
  );

  const labelInput = el("input", {
    attrs: {
      id: labelId,
      name: "label",
      type: "text",
      required: "",
      autocomplete: "off",
      "aria-describedby": labelErrorId,
    },
  });
  labelInput.value = holiday?.label ?? "";

  const labelError = el("p", { className: "form-field__error", attrs: { id: labelErrorId } });
  const labelField = el("div", { className: "form-field" });
  labelField.append(
    el("label", { text: "Libellé", attrs: { for: labelId } }),
    labelInput,
    labelError,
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
  const actions = el("div", { className: "holidays__form-actions" });
  actions.append(cancelButton, submitButton);

  form.append(title, dateField, labelField, actions);
  dialog.append(form);

  const updateHint = () => {
    const date = parseIsoDate(dateInput.value);
    const isWeekend = date !== null && (date.getDay() === 0 || date.getDay() === 6);
    weekendHint.textContent = isWeekend ? "Ce jour tombe un week-end." : "";
    weekendHint.hidden = !isWeekend;
  };
  updateHint();

  cancelButton.addEventListener("click", () => dialog.close("cancel"));
  dateInput.addEventListener("input", () => {
    clearFieldError(dateInput, dateError);
    updateHint();
  });
  labelInput.addEventListener("input", () => clearFieldError(labelInput, labelError));

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    clearFormError(form);
    clearFieldError(dateInput, dateError);
    clearFieldError(labelInput, labelError);

    const date = dateInput.value;
    const label = labelInput.value.trim();
    let valid = true;

    if (parseIsoDate(date) === null) {
      setFieldError(dateInput, dateError, "La date est obligatoire et doit être valide.");
      valid = false;
    }
    if (label === "") {
      setFieldError(labelInput, labelError, "Le libellé est obligatoire.");
      valid = false;
    }
    if (!valid) return;

    await saveHoliday(
      holiday,
      date,
      label,
      dateInput,
      dateError,
      form,
      submitButton,
      dialog,
      tableArea,
      yearSelect,
    );
  });

  dialog.addEventListener("close", () => dialog.remove());
  document.body.append(dialog);
  dialog.showModal();
  if (holiday) labelInput.focus();
  else dateInput.focus();
}

async function saveHoliday(
  holiday: HolidayDto | null,
  date: string,
  label: string,
  dateInput: HTMLInputElement,
  dateError: HTMLElement,
  form: HTMLFormElement,
  submitButton: HTMLButtonElement,
  dialog: HTMLDialogElement,
  tableArea: HTMLElement,
  yearSelect: HTMLSelectElement,
): Promise<void> {
  submitButton.disabled = true;
  try {
    if (holiday) {
      await updateHoliday(holiday.date, { date: holiday.date, label });
    } else {
      await createHoliday({ date, label });
    }

    dialog.close("saved");
    showToast(holiday ? "Jour férié modifié" : "Jour férié ajouté", "success");
    setYear(yearSelect, Number(date.slice(0, 4)));
    await loadHolidays(tableArea, yearSelect);
  } catch (error: unknown) {
    if (!holiday && error instanceof ApiException && error.status === 409) {
      setFieldError(dateInput, dateError, "Un jour férié existe déjà à cette date.");
      dateInput.focus();
      return;
    }
    showFormError(form, error);
  } finally {
    submitButton.disabled = false;
  }
}

function setYear(yearSelect: HTMLSelectElement, year: number): void {
  const value = String(year);
  if (!Array.from(yearSelect.options).some((option) => option.value === value)) {
    yearSelect.append(el("option", { text: value, attrs: { value } }));
    const sorted = Array.from(yearSelect.options).sort(
      (a, b) => Number(a.value) - Number(b.value),
    );
    yearSelect.replaceChildren(...sorted);
  }
  yearSelect.value = value;
}

function defaultDate(year: number): string {
  return year === CURRENT_YEAR ? toIsoDate(new Date()) : `${year}-01-01`;
}

function toIsoDate(date: Date): string {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
}

function errorState(error: unknown, onRetry: () => void): HTMLElement {
  const message = el("p", {
    className: "holidays__error-message",
    text: errorMessage(error),
    attrs: { role: "alert" },
  });
  const retryButton = el("button", {
    className: "btn",
    text: "Réessayer",
    attrs: { type: "button" },
  });
  retryButton.addEventListener("click", onRetry);

  const wrapper = el("div", { className: "holidays__error" });
  wrapper.append(message, retryButton);
  return wrapper;
}

/** Parses YYYY-MM-DD as a LOCAL date. `new Date("YYYY-MM-DD")` is UTC and can shift the day. */
function parseIsoDate(iso: string): Date | null {
  const [yearText, monthText, dayText] = iso.split("-");
  if (yearText === undefined || monthText === undefined || dayText === undefined) return null;

  const year = Number(yearText);
  const month = Number(monthText);
  const day = Number(dayText);
  if (!Number.isInteger(year) || !Number.isInteger(month) || !Number.isInteger(day)) return null;

  const date = new Date(year, month - 1, day);
  if (
    date.getFullYear() !== year ||
    date.getMonth() !== month - 1 ||
    date.getDate() !== day
  ) {
    return null;
  }
  return date;
}

function capitalize(text: string): string {
  return text.charAt(0).toUpperCase() + text.slice(1);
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
