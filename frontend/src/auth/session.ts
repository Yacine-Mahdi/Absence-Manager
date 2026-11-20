import { logout, me } from "../api/auth";
import { ApiException } from "../api/client";
import type { MeDto, Role } from "../api/types";

let currentUser: Promise<MeDto | null> | undefined;

export function requireUser(): Promise<MeDto | null> {
  // Cache the promise so concurrent callers share the same session check.
  return (currentUser ??= me().catch((error: unknown) => {
    currentUser = undefined;
    if (error instanceof ApiException && error.status === 401) return null;
    throw error;
  }));
}

export async function requireRole(roles: readonly Role[]): Promise<MeDto | null> {
  const user = await requireUser();
  if (!user || roles.includes(user.role)) return user;

  location.replace("/?access=denied");
  return null;
}

export async function signOut(): Promise<void> {
  try {
    await logout();
  } catch (error: unknown) {
    if (!(error instanceof ApiException) || error.status !== 401) throw error;
  }
  currentUser = undefined;
  location.replace("/login.html");
}
