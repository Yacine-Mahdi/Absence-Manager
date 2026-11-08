import "./styles";
import { api, csrfToken } from "./api/client";

const form = document.getElementById("login-form") as HTMLFormElement;
const errorBox = document.getElementById("login-error") as HTMLElement;

function showError(message: string) {
  errorBox.textContent = message;
  errorBox.hidden = false;
}

form.addEventListener("submit", async (e) => {
  e.preventDefault();
  errorBox.hidden = true;

  // 1. Ask the server for the CSRF cookie (public endpoint), 2. post the credentials.
  await api<void>("/api/auth/csrf");
  const res = await fetch("/login", {
    method: "POST",
    headers: { "X-XSRF-TOKEN": csrfToken(), "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams(new FormData(form) as unknown as Record<string, string>),
    credentials: "same-origin",
  });

  if (res.ok) location.href = "/";
  else showError("Email ou mot de passe incorrect.");
});
