import { api } from "./client";
import type { TeamDto, TeamRequest } from "./types";

export const listTeams = () => api<TeamDto[]>("/api/hr/teams");
export const createTeam = (r: TeamRequest) =>
  api<TeamDto>("/api/hr/teams", { method: "POST", body: JSON.stringify(r) });
export const updateTeam = (id: number, r: TeamRequest) =>
  api<TeamDto>(`/api/hr/teams/${id}`, { method: "PUT", body: JSON.stringify(r) });
export const deleteTeam = (id: number) => api<void>(`/api/hr/teams/${id}`, { method: "DELETE" });
