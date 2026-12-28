import "../styles";
import { api, ApiException } from "../api/client";
import { leaveTypeLabel, listLeaveTypes } from "../api/leaveTypes";
import { createRequest } from "../api/requests";
import type { LeaveRequestCreate, LeaveTypeDto, WorkingDayResponse } from "../api/types";
import { requireRole } from "../auth/session";
import { clearFormError, ruleMessage, showFormError, showFormErrorMessage } from "../components/form-error";
import { showToast } from "../components/toast";
import { el } from "../dom";
import { renderShell } from "../layout/shell";

// TODO(S2-09): replace with MeDto.paidLeaveBalance from GET /api/auth/me (null for HR).
// Demo fixture: Léa's balance in docs/scenarios.md.
const TEMPORARY_DEMO_PAID_LEAVE_BALANCE_DAYS = 10;
const PREVIEW_DEBOUNCE_MS = 300;
const ISO_DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/;
const REFUSED_SAVED_NOTE = "La demande refusée est enregistrée dans Mes demandes.";
const MOCK_REFUSED_NOTE = "Mode démo : refus simulé, aucune demande enregistrée.";

function isIsoDate(value: string): boolean {
  return ISO_DATE_PATTERN.test(value);
}

function isDateRangeValid(startDate: string, endDate: string): boolean {
  return isIsoDate(startDate) && isIsoDate(endDate) && startDate <= endDate;
}

function createField(
  label: string,
  input: HTMLElement,
  inputId: string,
): { wrapper: HTMLDivElement; error: HTMLParagraphElement } {
  const wrapper = el("div", { className: "form-field" });
  const labelEl = el("label", { text: label, attrs: { for: inputId } });
  const error = el("p", {
    className: "form-field__error",
    attrs: { id: `${inputId}-error`, role: "alert" },
  });
  wrapper.append(labelEl, input, error);
  return { wrapper, error };
}

function setFieldError(input: HTMLInputElement | HTMLSelectElement, error: HTMLParagraphElement, message: string): void {
  error.textContent = message;
  input.setAttribute("aria-invalid", "true");
  input.setAttribute("aria-describedby", error.id);
}

function clearFieldError(input: HTMLInputElement | HTMLSelectElement, error: HTMLParagraphElement): void {
  error.textContent = "";
  input.removeAttribute("aria-invalid");
  input.removeAttribute("aria-describedby");
}

async function getWorkingDaysPreview(startDate: string, endDate: string): Promise<WorkingDayResponse | null> {
  if (import.meta.env.VITE_MOCK === "true") {
    // Mock fixture for Scenario 2; the business calendar stays server-side.
    if (startDate === "2027-08-09" && endDate === "2027-08-13") {
      return { workingDays: 4 };
    }
    return null;
  }
  return api<WorkingDayResponse>(`/api/working-days?start=${encodeURIComponent(startDate)}&end=${encodeURIComponent(endDate)}`);
}

async function start(): Promise<void> {
  const app = document.getElementById("app");
  if (!app) return;

  const user = await requireRole(["EMPLOYEE", "MANAGER"]);
  if (!user) return;

  const content = el("section");
  content.append(el("h1", { text: "Nouvelle demande" }));

  const form = el("form", { className: "form" });
  form.noValidate = true;

  const typeSelect = el("select", { attrs: { id: "leave-type", name: "typeCode", required: "" } });
  const placeholderOption = el("option", { text: "Sélectionner un type", attrs: { value: "" } });
  placeholderOption.disabled = true;
  placeholderOption.selected = true;
  typeSelect.append(placeholderOption);

  const startInput = el("input", { attrs: { id: "start-date", name: "startDate", type: "date", required: "" } });
  const endInput = el("input", { attrs: { id: "end-date", name: "endDate", type: "date", required: "" } });

  const justificationCheckbox = el("input", {
    attrs: { id: "justification-provided", name: "justificationProvided", type: "checkbox" },
  });
  const justificationRefInput = el("input", {
    attrs: { id: "justification-ref", name: "justificationRef", type: "text", maxlength: "200" },
  });

  const typeField = createField("Type de congé", typeSelect, "leave-type");
  const startField = createField("Date de début", startInput, "start-date");
  const endField = createField("Date de fin", endInput, "end-date");

  const justificationWrapper = el("div", { className: "form-field" });
  const justificationToggle = el("label", { attrs: { for: "justification-provided" } });
  justificationToggle.append(justificationCheckbox, document.createTextNode(" Justificatif fourni"));
  const justificationRefGroup = el("div", { className: "form-field" });
  justificationRefGroup.append(
    el("label", { text: "Référence du justificatif", attrs: { for: "justification-ref" } }),
    justificationRefInput,
  );
  justificationWrapper.append(justificationToggle, justificationRefGroup);
  justificationWrapper.hidden = true;
  // .form-field sets display: grid, which beats the browser's [hidden] rule, so toggle display inline too.
  justificationWrapper.style.display = "none";

  const hint = el("p", { text: "" });
  const preview = el("p", { attrs: { "aria-live": "polite" }, text: "Jours ouvrés : —" });

  const submitButton = el("button", {
    className: "btn btn--primary",
    text: "Envoyer la demande",
    attrs: { type: "submit" },
  });

  form.append(typeField.wrapper, startField.wrapper, endField.wrapper, justificationWrapper, hint, preview, submitButton);
  content.append(form);
  app.replaceChildren(renderShell({ user }, content));

  let leaveTypes: LeaveTypeDto[] = [];
  let previewTimer: number | undefined;
  let previewGeneration = 0;
  let submitting = false;

  function selectedLeaveType(): LeaveTypeDto | undefined {
    return leaveTypes.find((leaveType) => leaveType.code === typeSelect.value);
  }

  function clearAllFieldErrors(): void {
    clearFieldError(typeSelect, typeField.error);
    clearFieldError(startInput, startField.error);
    clearFieldError(endInput, endField.error);
  }

  function updateHint(): void {
    const selected = selectedLeaveType();
    if (!selected) {
      hint.textContent = "";
      return;
    }
    const parts = [`Préavis : ${selected.noticeDays} jour(s) calendaire(s).`];
    if (selected.maxConsecutiveWorkingDays !== null) {
      parts.push(`Durée max : ${selected.maxConsecutiveWorkingDays} jours ouvrés.`);
    }
    hint.textContent = parts.join(" ");
  }

  function updateJustificationVisibility(): void {
    const selected = selectedLeaveType();
    const visible = selected?.requiresJustification === true;
    justificationWrapper.hidden = !visible;
    justificationWrapper.style.display = visible ? "" : "none";
    if (!visible) {
      justificationCheckbox.checked = false;
      justificationRefInput.value = "";
    }
  }

  async function refreshPreview(generation: number): Promise<void> {
    const startDate = startInput.value;
    const endDate = endInput.value;
    if (!isDateRangeValid(startDate, endDate)) {
      preview.textContent = "Jours ouvrés : —";
      return;
    }

    preview.textContent = "Calcul des jours ouvrés…";
    try {
      const result = await getWorkingDaysPreview(startDate, endDate);
      if (generation !== previewGeneration) return;
      if (!result) {
        preview.textContent = "Aperçu indisponible en mode démo pour cette période.";
        return;
      }

      let text = `${result.workingDays} jours ouvrés`;
      if (selectedLeaveType()?.deductsBalance) {
        // Demo-only hint until S2-09 exposes the real paidLeaveBalance.
        const remaining = TEMPORARY_DEMO_PAID_LEAVE_BALANCE_DAYS - result.workingDays;
        text += ` — Solde après (démo uniquement) : ${remaining} jours, calculé sur un solde fictif de ${TEMPORARY_DEMO_PAID_LEAVE_BALANCE_DAYS} jours (pas votre solde réel)`;
      }
      preview.textContent = text;
    } catch {
      if (generation !== previewGeneration) return;
      preview.textContent = "Aperçu des jours ouvrés indisponible pour le moment.";
    }
  }

  function schedulePreviewRefresh(): void {
    // Invalidate in-flight previews so stale responses are ignored.
    previewGeneration += 1;
    if (previewTimer !== undefined) {
      window.clearTimeout(previewTimer);
    }
    const generation = previewGeneration;
    previewTimer = window.setTimeout(() => {
      void refreshPreview(generation);
    }, PREVIEW_DEBOUNCE_MS);
  }

  typeSelect.addEventListener("change", () => {
    clearFieldError(typeSelect, typeField.error);
    updateHint();
    updateJustificationVisibility();
    schedulePreviewRefresh();
  });
  startInput.addEventListener("input", () => {
    clearFieldError(startInput, startField.error);
    schedulePreviewRefresh();
  });
  endInput.addEventListener("input", () => {
    clearFieldError(endInput, endField.error);
    schedulePreviewRefresh();
  });

  try {
    leaveTypes = await listLeaveTypes();
    for (const leaveType of leaveTypes) {
      typeSelect.append(el("option", { text: leaveTypeLabel(leaveType.code), attrs: { value: leaveType.code } }));
    }
  } catch (error: unknown) {
    showFormError(form, error);
  }

  form.addEventListener("submit", async (event: SubmitEvent) => {
    event.preventDefault();
    if (submitting) return;

    clearFormError(form);
    clearAllFieldErrors();

    const selected = selectedLeaveType();
    const startDate = startInput.value;
    const endDate = endInput.value;
    let hasLocalError = false;

    // Local validation only checks input shape (400-type problems we can pinpoint to one field).
    // Business rules (notice, balance, overlap, justification) are left to the server (422).
    if (!selected) {
      setFieldError(typeSelect, typeField.error, "Veuillez sélectionner un type de congé.");
      hasLocalError = true;
    }
    if (!isIsoDate(startDate)) {
      setFieldError(startInput, startField.error, "Veuillez saisir une date de début valide.");
      hasLocalError = true;
    }
    if (!isIsoDate(endDate)) {
      setFieldError(endInput, endField.error, "Veuillez saisir une date de fin valide.");
      hasLocalError = true;
    }
    if (isIsoDate(startDate) && isIsoDate(endDate) && startDate > endDate) {
      setFieldError(endInput, endField.error, "La date de fin doit être égale ou postérieure à la date de début.");
      hasLocalError = true;
    }

    if (hasLocalError || !selected) {
      return;
    }

    const requiresJustification = selected.requiresJustification;
    const justificationRefValue = justificationRefInput.value.trim();
    const payload: LeaveRequestCreate = {
      typeCode: selected.code,
      startDate,
      endDate,
      justificationProvided: requiresJustification ? justificationCheckbox.checked : false,
      justificationRef: requiresJustification && justificationRefValue !== "" ? justificationRefValue : null,
    };

    submitting = true;
    submitButton.disabled = true;
    try {
      await createRequest(payload);
      showToast("Demande envoyée.", "success");
      window.location.assign("/employee/my-requests.html");
    } catch (error: unknown) {
      if (error instanceof ApiException && error.status === 422) {
        const refusal = ruleMessage(error).trim();
        const refusalSentence = /[.!?]$/.test(refusal) ? refusal : `${refusal}.`;
        // Real 422s are saved by the backend (contract D1); mock 422s are not persisted.
        const note = import.meta.env.VITE_MOCK === "true" ? MOCK_REFUSED_NOTE : REFUSED_SAVED_NOTE;
        showFormErrorMessage(
          form,
          `${refusalSentence} ${note}`,
          error.body.rule ?? null,
        );
      } else {
        // 400 returns only rule/message: display the form-level message.
        showFormError(form, error);
      }
      submitting = false;
      submitButton.disabled = false;
    }
  });
}

start().catch((error: unknown) => {
  console.error(error);
});
