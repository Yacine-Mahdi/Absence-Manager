import "./styles";
import "./components/status-badge";
import { logout, me } from "./api/auth";

async function start() {
  const app = document.getElementById("app");
  if (!app) return;

  const user = await me(); // 401 => api() redirects to /login.html

  const header = document.createElement("header");
  header.className = "topbar";

  const title = document.createElement("strong");
  title.textContent = "Gestion des absences";

  const who = document.createElement("span");
  who.className = "topbar__user";
  who.textContent = `${user.fullName} (${user.role})`;

  const btn = document.createElement("button");
  btn.className = "btn";
  btn.textContent = "Se déconnecter";
  btn.addEventListener("click", async () => {
    await logout();
    location.href = "/login.html";
  });

  header.append(title, who, btn);

  const main = document.createElement("main");
  main.className = "content";
  const h1 = document.createElement("h1");
  h1.textContent = `Bonjour ${user.fullName}`;
  const p = document.createElement("p");
  p.textContent = "Boilerplate OK. Build your pages in src/pages/ and add them to index.html.";
  main.append(h1, p);

  app.replaceChildren(header, main);
}

start().catch((e) => console.error(e));
