import "./styles";
import "./components/status-badge";
import { requireUser } from "./auth/session";
import { showToast } from "./components/toast";
import { renderShell } from "./layout/shell";

async function start() {
  const app = document.getElementById("app");
  if (!app) return;

  const user = await requireUser();
  if (!user) return;

  const content = document.createElement("section");
  const h1 = document.createElement("h1");
  h1.textContent = `Bonjour ${user.fullName}`;
  const p = document.createElement("p");
  p.textContent = "Boilerplate OK. Build your pages in src/pages/ and add them to index.html.";
  content.append(h1, p);

  app.replaceChildren(renderShell({ user }, content));

  const url = new URL(location.href);
  if (url.searchParams.get("access") === "denied") {
    url.searchParams.delete("access");
    history.replaceState(history.state, "", url);
    showToast("Vous n’avez pas accès à cette page.", "error");
  }
}

start().catch((e) => console.error(e));
