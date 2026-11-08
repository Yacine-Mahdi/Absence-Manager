import type { ApiError } from "./types";

/** Spring's CookieCsrfTokenRepository stores the token in the XSRF-TOKEN cookie. */
export function csrfToken(): string {
  const m = document.cookie.match(/XSRF-TOKEN=([^;]+)/);
  return m?.[1] ? decodeURIComponent(m[1]) : "";
}

/** Thrown for every non-2xx answer. `body.rule` names the violated business rule, if any. */
export class ApiException extends Error {
  constructor(
    public readonly status: number,
    public readonly body: ApiError,
  ) {
    super(body.message);
  }
}

/** All HTTP goes through this function: CSRF header, 401 handling, typed errors. */
export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
  const method = init.method ?? "GET";
  const headers = new Headers(init.headers);
  // FormData (file upload): let the browser set multipart/form-data with its boundary.
  if (init.body && !(init.body instanceof FormData)) headers.set("Content-Type", "application/json");
  if (method !== "GET") headers.set("X-XSRF-TOKEN", csrfToken());

  const res = await fetch(path, { ...init, headers, credentials: "same-origin" });

  if (res.status === 401) {
    location.href = "/login.html";
    throw new ApiException(401, { message: "Not authenticated" });
  }
  if (!res.ok) {
    const body = (await res.json().catch(() => ({ message: res.statusText }))) as ApiError;
    throw new ApiException(res.status, body);
  }
  return res.status === 204 ? (undefined as T) : ((await res.json()) as T);
}

export const post = <T>(path: string, data?: unknown) =>
  api<T>(path, { method: "POST", body: data === undefined ? undefined : JSON.stringify(data) });
