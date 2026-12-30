import { leaveTypeLabel } from "../api/leaveTypes";
import { applyOptimization, runOptimization } from "../api/optimization";
import { listTeams } from "../api/teams";
import type { MeDto, OptimizationResultDto } from "../api/types";
import { confirmDialog } from "../components/confirm-dialog";
import { ruleMessage } from "../components/form-error";
import { showToast } from "../components/toast";
import { el } from "../dom";

const COLUMNS = ["Employé", "Type", "Période", "Jours ouvrés", "Rotation", "Ancienneté", "Score", "Optimisation", "Premier arrivé"];

/** Optimizer panel of the inbox: propose a plan for one window, compare it with FIFO, then apply it. */
export function renderOptimizer(user: MeDto, onApplied: () => Promise<void>): HTMLElement {
  const section = el("section", { className: "optimizer", attrs: { "aria-labelledby": "optimizer-title" } });
  const form = el("form", { className: "optimizer__form" });
  const start = el("input", { attrs: { type: "date", name: "windowStart", required: "" } });
  const end = el("input", { attrs: { type: "date", name: "windowEnd", required: "" } });
  const teamSelect = el("select", { attrs: { name: "teamId", required: "" } });
  const result = el("div", { className: "optimizer__result" });

  form.append(field("Début de la période", start), field("Fin de la période", end));
  if (user.role === "HR") {
    form.append(field("Équipe", teamSelect));
    void loadTeams(teamSelect);
  }
  const runButton = el("button", { className: "btn btn--primary", text: "Optimiser", attrs: { type: "submit" } });
  form.append(runButton);

  form.addEventListener("submit", (event) => {
    event.preventDefault();
    void (async () => {
      runButton.disabled = true;
      try {
        const plan = await runOptimization({
          teamId: user.role === "HR" ? Number(teamSelect.value) : null,
          windowStart: start.value,
          windowEnd: end.value,
        });
        result.replaceChildren(renderPlan(plan, result, onApplied));
      } catch (error: unknown) {
        result.replaceChildren(el("p", { className: "optimizer__error", text: ruleMessage(error), attrs: { role: "alert" } }));
      } finally {
        runButton.disabled = false;
      }
    })();
  });

  section.append(
    el("h2", { className: "optimizer__title", text: "Optimiser une période", attrs: { id: "optimizer-title" } }),
    el("p", {
      className: "optimizer__help",
      text: "Score = 5 × rotation + ancienneté (max 10). Les demandes sont accordées par score tant que l'effectif minimum est respecté chaque jour.",
    }),
    form,
    result,
  );
  return section;
}

function field(label: string, control: HTMLElement): HTMLElement {
  const wrapper = el("label", { className: "form-field" });
  wrapper.append(el("span", { text: label }), control);
  return wrapper;
}

async function loadTeams(select: HTMLSelectElement): Promise<void> {
  try {
    for (const team of await listTeams()) {
      select.append(el("option", { text: team.name, attrs: { value: String(team.id) } }));
    }
  } catch (error: unknown) {
    showToast(ruleMessage(error), "error");
  }
}

function renderPlan(plan: OptimizationResultDto, area: HTMLElement, onApplied: () => Promise<void>): HTMLElement {
  const box = el("div", { className: "optimizer__plan" });
  if (plan.items.length === 0) {
    box.append(el("p", { className: "optimizer__info", text: "Aucune demande en attente sur cette période." }));
    return box;
  }

  box.append(el("p", {
    className: "optimizer__summary",
    text: `Valeur de l'optimisation : ${plan.totalValue} — premier arrivé, premier servi : ${plan.fifoValue}`,
  }));

  const wrapper = el("div", { className: "table__wrapper" });
  const table = el("table", { className: "table" });
  const headRow = el("tr");
  for (const label of COLUMNS) {
    headRow.append(el("th", { className: "table__head-cell", text: label, attrs: { scope: "col" } }));
  }
  table.createTHead().append(headRow);
  const body = table.createTBody();
  for (const item of plan.items) {
    const row = el("tr", { className: item.granted ? "optimizer__row--granted" : "" });
    for (const text of [
      item.employeeName,
      leaveTypeLabel(item.typeCode),
      `${item.startDate} → ${item.endDate}`,
      String(item.workingDays),
      item.rotation ? "1" : "0",
      `${item.seniorityYears} an(s)`,
      String(item.score),
      item.granted ? "Accordée" : "Refusée",
      item.fifoGranted ? "Accordée" : "Refusée",
    ]) {
      row.append(el("td", { className: "table__cell", text }));
    }
    body.append(row);
  }
  wrapper.append(table);
  box.append(wrapper);

  if (plan.applied) {
    box.append(el("p", { className: "optimizer__info", text: "Plan appliqué." }));
    return box;
  }
  const applyButton = el("button", { className: "btn btn--primary", text: "Valider le plan", attrs: { type: "button" } });
  applyButton.addEventListener("click", () => {
    void (async () => {
      const granted = plan.items.filter((item) => item.granted).length;
      const ok = await confirmDialog(
        `${granted} demande(s) seront approuvées et ${plan.items.length - granted} refusée(s).`,
        { confirmLabel: "Valider le plan" },
      );
      if (!ok) return;
      applyButton.disabled = true;
      try {
        const applied = await applyOptimization(plan.runId);
        showToast("Plan appliqué", "success");
        area.replaceChildren(renderPlan(applied, area, onApplied));
        await onApplied();
      } catch (error: unknown) {
        showToast(ruleMessage(error), "error");
        applyButton.disabled = false;
      }
    })();
  });
  box.append(applyButton);
  return box;
}
