import "./styles";
import "./components/status-badge";
import { me } from "./api/auth";
import { renderShell } from "./layout/shell";

async function start() {
  const app = document.getElementById("app");
  if (!app) return;

  const user = await me(); 

  const content = document.createElement("section");
  const h1 = document.createElement("h1");
  h1.textContent = `Bonjour ${user.fullName}`;
  const p = document.createElement("p");
  p.textContent = "Boilerplate OK. Build your pages in src/pages/ and add them to index.html.";
  content.append(h1, p);

  app.replaceChildren(renderShell({ user }, content));
}

start().catch((e) => console.error(e));
