import { api } from "./client";
import type { HolidayDto, HolidayRequest } from "./types";

export const listHolidays = (year: number) =>
  api<HolidayDto[]>(`/api/holidays?year=${year}`);

export const createHoliday = (request: HolidayRequest) =>
  api<HolidayDto>("/api/hr/holidays", {
    method: "POST",
    body: JSON.stringify(request),
  });

export const updateHoliday = (date: string, request: HolidayRequest) =>
  api<HolidayDto>(`/api/hr/holidays/${date}`, {
    method: "PUT",
    body: JSON.stringify(request),
  });

export const deleteHoliday = (date: string) =>
  api<void>(`/api/hr/holidays/${date}`, {
    method: "DELETE",
  });
