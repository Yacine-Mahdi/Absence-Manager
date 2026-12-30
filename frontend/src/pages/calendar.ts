import "../styles";
import "../styles/pages/calendar.css";
import { Calendar, type EventInput } from "@fullcalendar/core";
import frLocale from "@fullcalendar/core/locales/fr";
import dayGridPlugin from "@fullcalendar/daygrid";
import { listHolidays } from "../api/holidays";
import { leaveTypeLabel } from "../api/leaveTypes";
import { teamAbsences } from "../api/requests";
import { listTeams } from "../api/teams";
import type { TeamAbsenceDto } from "../api/types";
import { requireRole } from "../auth/session";
import { ruleMessage } from "../components/form-error";
import { statusLabel } from "../components/status-badge";
import { showToast } from "../components/toast";
import { el } from "../dom";
import { renderShell } from "../layout/shell";

async function start(): Promise<void> {
  const app = document.getElementById("app");
  if (!app) return;
  const user = await requireRole(["EMPLOYEE", "MANAGER", "HR"]);
  if (!user) return;

  const content = el("section", { className: "calendar" });
  content.append(el("h1", { className: "calendar__title", text: "Calendrier de l'équipe" }));

  // HR has no team: HR picks one, the others always see their own team.
  let teamSelect: HTMLSelectElement | null = null;
  if (user.role === "HR") {
    teamSelect = el("select", { attrs: { "aria-label": "Équipe" } });
    const label = el("label", { className: "form-field calendar__team" });
    label.append(el("span", { text: "Équipe" }), teamSelect);
    content.append(label);
    try {
      for (const team of await listTeams()) {
        teamSelect.append(el("option", { text: team.name, attrs: { value: String(team.id) } }));
      }
    } catch (error: unknown) {
      showToast(ruleMessage(error), "error");
    }
  }

  const legend = el("p", { className: "calendar__legend" });
  legend.append(
    el("span", { className: "calendar__swatch calendar__swatch--paid", text: "Congé payé" }),
    el("span", { className: "calendar__swatch calendar__swatch--other", text: "Autres absences" }),
    el("span", { className: "calendar__swatch calendar__swatch--holiday", text: "Jour férié" }),
  );
  const target = el("div", { className: "calendar__grid" });
  content.append(legend, target);
  app.replaceChildren(renderShell({ user }, content));

  const calendar = new Calendar(target, {
    plugins: [dayGridPlugin],
    initialView: "dayGridMonth",
    locale: frLocale,
    firstDay: 1,
    height: "auto",
    events: (info, success, failure) => {
      const from = info.startStr.slice(0, 10);
      // FullCalendar's end is exclusive: the last visible day is the day before.
      const to = addDays(info.endStr.slice(0, 10), -1);
      const teamId = teamSelect ? Number(teamSelect.value) : undefined;
      void Promise.all([teamAbsences(from, to, teamId), holidaysBetween(from, to)])
        .then(([absences, holidays]) => success([...toEvents(absences), ...holidays]))
        .catch((error: unknown) => {
          showToast(ruleMessage(error), "error");
          failure(error instanceof Error ? error : new Error(String(error)));
        });
    },
  });
  calendar.render();
  teamSelect?.addEventListener("change", () => calendar.refetchEvents());
}

// One event per request: its days are grouped, the end is the last day + 1 (exclusive).
function toEvents(absences: TeamAbsenceDto[]): EventInput[] {
  const byRequest = new Map<number, TeamAbsenceDto[]>();
  for (const day of absences) {
    const days = byRequest.get(day.requestId) ?? [];
    days.push(day);
    byRequest.set(day.requestId, days);
  }
  const events: EventInput[] = [];
  for (const [requestId, days] of byRequest) {
    const sorted = days.map((d) => d.day).sort();
    const first = days[0];
    const firstDay = sorted[0];
    const lastDay = sorted[sorted.length - 1];
    if (!first || !firstDay || !lastDay) continue;
    events.push({
      id: String(requestId),
      title: `${first.userFullName} – ${leaveTypeLabel(first.typeCode)} (${statusLabel(first.status)})`,
      start: firstDay,
      end: addDays(lastDay, 1),
      allDay: true,
      classNames: [first.typeCode === "PAID" ? "calendar__event--paid" : "calendar__event--other"],
    });
  }
  return events;
}

async function holidaysBetween(from: string, to: string): Promise<EventInput[]> {
  const years = new Set([Number(from.slice(0, 4)), Number(to.slice(0, 4))]);
  const lists = await Promise.all([...years].map((year) => listHolidays(year)));
  return lists.flat()
    .filter((h) => h.date >= from && h.date <= to)
    .map((h) => ({
      start: h.date,
      allDay: true,
      display: "background",
      title: h.label,
      classNames: ["calendar__holiday"],
    }));
}

// ISO date arithmetic in UTC, so the day never shifts with the browser's time zone.
function addDays(isoDate: string, days: number): string {
  const date = new Date(`${isoDate}T00:00:00Z`);
  date.setUTCDate(date.getUTCDate() + days);
  return date.toISOString().slice(0, 10);
}

void start();
