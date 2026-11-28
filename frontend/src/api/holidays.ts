import { api, post } from "./client";
import type { Holiday } from "./types";

export const listHolidays = (year: number): Promise<Holiday[]> => {
  return api<Holiday[]>(`/api/holidays?year=${year}`);
};

export const createHoliday = (data: Holiday): Promise<Holiday> => {
  return post<Holiday>("/api/hr/holidays", data);
};

export const updateHoliday = (
  date: string,
  data: Holiday
): Promise<Holiday> => {
  return api<Holiday>(`/api/hr/holidays/${date}`, {
    method: "PUT",
    body: JSON.stringify(data),
  });
};

export const deleteHoliday = (date: string): Promise<void> => {
  return api<void>(`/api/hr/holidays/${date}`, {
    method: "DELETE",
  });
};
