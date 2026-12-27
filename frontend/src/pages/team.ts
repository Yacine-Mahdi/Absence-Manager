import "../styles";
import { requireRole } from "../auth/session";
import { el } from "../dom";
import { renderShell } from "../layout/shell";

async function start(): Promise<void> {
  const app = document.getElementById("app");
  if (!app) return;

  const user = await requireRole(["EMPLOYEE", "MANAGER", "HR"]);
  if (!user) return;

  const content = el("section");
  content.append(el("h1", { text: "Absences de l'équipe" }));

  app.replaceChildren(renderShell({ user }, content));
}

start().catch((error: unknown) => {
  console.error(error);
});
