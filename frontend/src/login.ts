import "./styles";
import { ensureCsrfToken } from "./api/client";

const form = document.querySelector<HTMLFormElement>("#login-form")!;
const email = document.querySelector<HTMLInputElement>("#email")!;
const password = document.querySelector<HTMLInputElement>("#password")!;
const button = form.querySelector<HTMLButtonElement>("button[type=submit]")!;
const errorBox = document.querySelector<HTMLElement>("#login-error")!;

const unavailable = "Serveur injoignable. Réessayez dans un instant.";
const failed = "La connexion a échoué. Réessayez.";

function showError(message: string): void {
  errorBox.textContent = message;
  errorBox.hidden = false;
}

form.addEventListener("submit", async (event) => {
  event.preventDefault();
  if (button.disabled) return;

  button.disabled = true;
  errorBox.hidden = true;
  let navigating = false;
  let focusTarget: HTMLElement = button;

  try {
    const token = await ensureCsrfToken();
    const response = await fetch("/login", {
      method: "POST",
      headers: { "X-XSRF-TOKEN": token },
      body: new URLSearchParams({ username: email.value, password: password.value }),
      credentials: "same-origin",
    });

    if (response.ok) {
      location.replace("/");
      navigating = true;
    } else if (response.status === 401) {
      showError("Email ou mot de passe incorrect.");
      focusTarget = password;
      password.select();
    } else {
      showError(response.status >= 500 ? unavailable : failed);
    }
  } catch (error: unknown) {
    showError(error instanceof TypeError ? unavailable : failed);
  } finally {
    if (!navigating) {
      button.disabled = false;
      focusTarget.focus();
    }
  }
});

async function checkSession(): Promise<void> {
  try {
    // An anonymous visitor gets 401 here, which is expected on the login page.
    const response = await fetch("/api/auth/me", { credentials: "same-origin", cache: "no-store" });
    if (response.ok) {
      location.replace("/");
      return;
    }
    if (response.status >= 500) showError(unavailable);
  } catch {
    showError(unavailable);
  }

  button.disabled = false;
  if (document.activeElement === document.body) email.focus();
}

void checkSession();
