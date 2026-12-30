import "../styles";
import "../styles/pages/team.css";
import { listHolidays } from "../api/holidays";
import { leaveTypeLabel } from "../api/leaveTypes";
import { teamAbsences } from "../api/requests";
import { listTeams } from "../api/teams";
import type { MeDto, TeamAbsenceDto } from "../api/types";
import { requireRole } from "../auth/session";
import { ruleMessage } from "../components/form-error";
import "../components/status-badge";
import { el } from "../dom";
import { renderShell } from "../layout/shell";

const COLUMNS = ["Jour", "Employé", "Type", "Statut"];

// Elements filled by refresh(). Created once in start().
interface View {
  from: HTMLInputElement;
  to: HTMLInputElement;
  team: HTMLSelectElement | null; // HR only: HR has no team, so HR chooses one
  tableArea: HTMLDivElement;
}

// Each refresh gets a number; an older answer that arrives late is dropped (see myRequests.ts).
let lastRefresh = 0;

async function start(): Promise<void> {
  const app = document.getElementById("app");
  if (!app) return;

  const user = await requireRole(["EMPLOYEE", "MANAGER", "HR"]);
  if (!user) return;

  const [firstDay, lastDay] = currentMonth();
  const from = dateInput("team-from", firstDay);
  const to = dateInput("team-to", lastDay);

  const filters = el("div", { className: "team-absences__filters" });
  filters.append(field("Du", from), field("Au", to));

  const team = user.role === "HR" ? await teamSelect() : null;
  if (team) filters.append(field("Équipe", team));

  const tableArea = el("div", { className: "team-absences__table" });
  const content = el("section", { className: "team-absences" });
  content.append(
    el("h1", { className: "team-absences__title", text: "Absences de l'équipe", attrs: { id: "team-title" } }),
    el("p", { className: "team-absences__hint", text: hintFor(user) }),
    filters,
    tableArea,
  );
  app.replaceChildren(renderShell({ user }, content));

  const view: View = { from, to, team, tableArea };
  for (const control of [from, to, team]) control?.addEventListener("change", () => void refresh(view));
  await refresh(view);
}

/** Loads the absences and the holidays of the period, then draws the table. */
async function refresh(view: View): Promise<void> {
  const id = ++lastRefresh;
  const from = view.from.value;
  const to = view.to.value;
  view.tableArea.replaceChildren(el("p", { className: "team-absences__info", text: "Chargement…" }));

  const teamId = view.team?.value ? Number(view.team.value) : undefined;
  // Both calls in parallel. Holidays are a bonus: if they fail, the absences still show.
  const [absencesResult, holidaysResult] = await Promise.allSettled([
    teamAbsences(from, to, teamId),
    holidaysBetween(from, to),
  ]);
  if (id !== lastRefresh) return; // a newer refresh started: drop this old answer

  if (absencesResult.status === "rejected") {
    // The server checks the period (valid, max 92 days) and answers 400 with a French message.
    view.tableArea.replaceChildren(
      el("p", { className: "team-absences__error", text: ruleMessage(absencesResult.reason), attrs: { role: "alert" } }),
    );
    return;
  }
  const holidays = holidaysResult.status === "fulfilled" ? holidaysResult.value : new Map<string, string>();
  view.tableArea.replaceChildren(renderTable(from, to, absencesResult.value, holidays));
}

/**
 * One block of rows per working day that has something to show (absences or a holiday).
 * Weekends are skipped. The type comes from the server as is: it already says "ABSENT"
 * for a colleague's confidential absence. The browser never masks anything itself.
 */
function renderTable(from: string, to: string, absences: TeamAbsenceDto[], holidays: Map<string, string>): HTMLElement {
  const byDay = groupByDay(absences);
  const wrapper = el("div", { className: "table__wrapper" });
  const table = el("table", { className: "table", attrs: { "aria-labelledby": "team-title" } });

  const headRow = el("tr");
  for (const label of COLUMNS) {
    headRow.append(el("th", { className: "table__head-cell table__head-cell--sticky", text: label, attrs: { scope: "col" } }));
  }
  table.createTHead().append(headRow);
  const body = table.createTBody();

  for (const day of workingDays(from, to)) {
    const holiday = holidays.get(day);
    const dayAbsences = byDay.get(day) ?? [];

    if (holiday) {
      const row = el("tr", { className: "team-absences__holiday" });
      row.append(
        el("td", { className: "table__cell team-absences__day", text: formatDay(day) }),
        el("td", { className: "table__cell", text: `Jour férié : ${holiday}`, attrs: { colspan: "3" } }),
      );
      body.append(row);
    }
    dayAbsences.forEach((absence, index) => {
      const row = el("tr");
      // The day is written once, on the first row of the day: easier to read.
      row.append(el("td", { className: "table__cell team-absences__day", text: index === 0 && !holiday ? formatDay(day) : "" }));
      const statusCell = el("td", { className: "table__cell" });
      statusCell.append(el("status-badge", { attrs: { status: absence.status } }));
      row.append(
        el("td", { className: "table__cell", text: absence.userFullName }),
        el("td", { className: "table__cell", text: leaveTypeLabel(absence.typeCode) }),
        statusCell,
      );
      body.append(row);
    });
  }

  if (body.rows.length === 0) {
    const row = el("tr", { className: "table__row--empty" });
    row.append(el("td", { className: "table__cell", text: "Aucune absence sur cette période", attrs: { colspan: String(COLUMNS.length) } }));
    body.append(row);
  }
  wrapper.append(table);
  return wrapper;
}

/** "2027-07-28" -> [Karim, Sonia]. A Map keeps the days in the order the server sent them. */
function groupByDay(absences: TeamAbsenceDto[]): Map<string, TeamAbsenceDto[]> {
  const byDay = new Map<string, TeamAbsenceDto[]>();
  for (const absence of absences) {
    const list = byDay.get(absence.day) ?? [];
    list.push(absence);
    byDay.set(absence.day, list);
  }
  return byDay;
}

/** Holidays of every year the period touches, as "date -> label" (a period can cross 31 December). */
async function holidaysBetween(from: string, to: string): Promise<Map<string, string>> {
  const years = new Set([Number(from.slice(0, 4)), Number(to.slice(0, 4))]);
  const lists = await Promise.all([...years].map((year) => listHolidays(year)));
  const map = new Map<string, string>();
  for (const holiday of lists.flat()) map.set(holiday.date, holiday.label);
  return map;
}

/** HR picks the team. The first team is selected by default. */
async function teamSelect(): Promise<HTMLSelectElement> {
  const select = el("select", { attrs: { id: "team-team", name: "team" } });
  try {
    for (const team of await listTeams()) {
      select.append(el("option", { text: team.name, attrs: { value: String(team.id) } }));
    }
  } catch {
    select.append(el("option", { text: "Équipes indisponibles", attrs: { value: "" } }));
  }
  return select;
}

function hintFor(user: MeDto): string {
  return user.role === "EMPLOYEE"
    ? "Les absences confidentielles de vos collègues apparaissent comme « Absent »."
    : "Vous voyez le type de chaque absence.";
}

function dateInput(id: string, value: string): HTMLInputElement {
  return el("input", { attrs: { id, type: "date", value, required: "" } });
}

function field(label: string, control: HTMLElement): HTMLElement {
  const wrapper = el("div", { className: "form-field" });
  wrapper.append(el("label", { text: label, attrs: { for: control.id } }), control);
  return wrapper;
}

// --- Date helpers. Dates stay ISO strings; Date.UTC avoids any time-zone shift. ---

/** Every Monday-Friday between from and to (both included). */
function workingDays(from: string, to: string): string[] {
  const days: string[] = [];
  for (let day = from; day <= to && days.length < 200; day = addOneDay(day)) {
    const weekDay = utc(day).getUTCDay(); // 0 = Sunday, 6 = Saturday
    if (weekDay !== 0 && weekDay !== 6) days.push(day);
  }
  return days;
}

function addOneDay(iso: string): string {
  const date = utc(iso);
  date.setUTCDate(date.getUTCDate() + 1);
  return date.toISOString().slice(0, 10);
}

function utc(iso: string): Date {
  // slice() always gives a string, so TypeScript knows no part is undefined.
  return new Date(Date.UTC(Number(iso.slice(0, 4)), Number(iso.slice(5, 7)) - 1, Number(iso.slice(8, 10))));
}

/** First and last day of the current month, in local time. */
function currentMonth(): [string, string] {
  const now = new Date();
  const year = now.getFullYear();
  const month = now.getMonth(); // 0-based
  const last = new Date(Date.UTC(year, month + 1, 0)).getUTCDate(); // day 0 of next month = last day
  const mm = String(month + 1).padStart(2, "0");
  return [`${year}-${mm}-01`, `${year}-${mm}-${String(last).padStart(2, "0")}`];
}

/** "2027-07-28" -> "mer. 28/07". */
function formatDay(iso: string): string {
  const names = ["dim.", "lun.", "mar.", "mer.", "jeu.", "ven.", "sam."];
  return `${names[utc(iso).getUTCDay()]} ${iso.slice(8, 10)}/${iso.slice(5, 7)}`;
}

start().catch((error: unknown) => {
  console.error(error);
});
