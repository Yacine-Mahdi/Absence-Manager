import { api } from "./client";
import type { MeDto } from "./types";

export const me = () => api<MeDto>("/api/auth/me");
export const logout = () => api<void>("/logout", { method: "POST" });
