import "../styles";
import "../styles/pages/dashboard.css";
import { BarController, BarElement, CategoryScale, Chart, LinearScale, Tooltip } from "chart.js";
import { leaveTypeLabel } from "../api/leaveTypes";
import { teamStats } from "../api/stats";
import { listTeams } from "../api/teams";
import type { TeamStatsDto } from "../api/types";
import { requireRole } from "../auth/session";
import { ruleMessage } from "../components/form-error";
import { showToast } from "../components/toast";
import { el } from "../dom";
import { renderShell } from "../layout/shell";

Chart.register(BarController, BarElement, CategoryScale, LinearScale, Tooltip);

const EMPLOYEE_COLUMNS = ["Employé", "Jours d'absence", "dont congés payés", "Solde congés payés"];
const dayCount = new Intl.NumberFormat("fr-FR", { maximumFractionDigits: 1 });

let chart: Chart | null = null;
let lastRefresh = 0;

async function start(): Promise<void> {
  const app = document.getElementById("app");
  if (!app) return;
  const user = await requireRole(["MANAGER", "HR"]);
  if (!user) return;

  const month = el("input", { attrs: { type: "month", value: new Date().toISOString().slice(0, 7), required: "" } });
  const filters = el("div", { className: "dashboard__filters" });
  filters.append(field("Mois", month));

  let teamSelect: HTMLSelectElement | null = null;
  if (user.role === "HR") {
    teamSelect = el("select");
    filters.append(field("Équipe", teamSelect));
    try {
      for (const team of await listTeams()) {
        teamSelect.append(el("option", { text: team.name, attrs: { value: String(team.id) } }));
      }
    } catch (error: unknown) {
      showToast(ruleMessage(error), "error");
    }
  }

  const body = el("div", { className: "dashboard__body" });
  const content = el("section", { className: "dashboard" });
  content.append(el("h1", { className: "dashboard__title", text: "Tableau de bord" }), filters, body);
  app.replaceChildren(renderShell({ user }, content));

  const reload = () => void refresh(body, month.value, teamSelect ? Number(teamSelect.value) : undefined);
  month.addEventListener("change", reload);
  teamSelect?.addEventListener("change", reload);
  reload();
}

function field(label: string, control: HTMLElement): HTMLElement {
  const wrapper = el("label", { className: "form-field" });
  wrapper.append(el("span", { text: label }), control);
  return wrapper;
}

async function refresh(body: HTMLElement, month: string, teamId?: number): Promise<void> {
  if (!month) return;
  const id = ++lastRefresh;
  body.replaceChildren(el("p", { className: "dashboard__info", text: "Chargement…" }));
  let stats: TeamStatsDto;
  try {
    stats = await teamStats(month, teamId);
  } catch (error: unknown) {
    if (id !== lastRefresh) return;
    body.replaceChildren(el("p", { className: "dashboard__error", text: ruleMessage(error), attrs: { role: "alert" } }));
    return;
  }
  if (id !== lastRefresh) return;

  const cards = el("div", { className: "dashboard__cards" });
  cards.append(
    card("Taux d'absence", `${dayCount.format(stats.absenceRate)} %`,
      `${stats.absentDays} jours / (${stats.teamSize} × ${stats.workingDays} jours ouvrés)`),
    card("Jours d'absence", String(stats.absentDays), "jours ouvrés approuvés"),
    card("Conflits détectés", String(stats.conflicts), "règles violées à la saisie"),
    card("Effectif", String(stats.teamSize), stats.teamName),
  );

  const canvas = el("canvas", { attrs: { role: "img", "aria-label": "Jours d'absence par type" } });
  const chartBox = el("div", { className: "dashboard__chart" });
  chartBox.append(el("h2", { className: "dashboard__subtitle", text: "Jours d'absence par type" }), canvas);

  body.replaceChildren(cards, chartBox, employeeTable(stats));
  drawChart(canvas, stats);
}

function card(title: string, value: string, detail: string): HTMLElement {
  const box = el("div", { className: "card dashboard__card" });
  box.append(
    el("p", { className: "dashboard__card-title", text: title }),
    el("p", { className: "dashboard__card-value", text: value }),
    el("p", { className: "dashboard__card-detail", text: detail }),
  );
  return box;
}

function drawChart(canvas: HTMLCanvasElement, stats: TeamStatsDto): void {
  chart?.destroy();
  const brand = getComputedStyle(document.documentElement).getPropertyValue("--color-brand").trim();
  chart = new Chart(canvas, {
    type: "bar",
    data: {
      labels: stats.byType.map((t) => leaveTypeLabel(t.typeCode)),
      datasets: [{ label: "Jours", data: stats.byType.map((t) => t.days), backgroundColor: brand }],
    },
    options: { scales: { y: { beginAtZero: true, ticks: { precision: 0 } } } },
  });
}

function employeeTable(stats: TeamStatsDto): HTMLElement {
  const wrapper = el("div", { className: "table__wrapper" });
  const table = el("table", { className: "table" });
  const headRow = el("tr");
  for (const label of EMPLOYEE_COLUMNS) {
    headRow.append(el("th", { className: "table__head-cell", text: label, attrs: { scope: "col" } }));
  }
  table.createTHead().append(headRow);
  const rows = table.createTBody();
  for (const e of stats.employees) {
    const row = el("tr");
    for (const text of [
      e.fullName,
      String(e.absentDays),
      String(e.paidDays),
      e.paidLeaveBalance === null ? "—" : dayCount.format(e.paidLeaveBalance),
    ]) {
      row.append(el("td", { className: "table__cell", text }));
    }
    rows.append(row);
  }
  wrapper.append(table);
  return wrapper;
}

void start();
