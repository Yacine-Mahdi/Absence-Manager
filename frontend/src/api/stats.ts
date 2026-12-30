import { api } from "./client";
import type { TeamStatsDto } from "./types";

export function teamStats(month: string, teamId?: number): Promise<TeamStatsDto> {
  const query = new URLSearchParams({ month });
  if (teamId !== undefined) query.set("teamId", String(teamId));
  return api<TeamStatsDto>(`/api/manager/stats?${query.toString()}`);
}
