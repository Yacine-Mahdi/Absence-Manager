// Every Java DTO record has a matching interface here.
// Change both in the SAME pull request.

export type Role = "EMPLOYEE" | "MANAGER" | "HR";
export type LeaveType = "PAID" | "UNPAID" | "SICK" | "BIRTH" | "BEREAVEMENT" | "ABSENT";
export type LeaveStatus = "PENDING" | "APPROVED" | "REJECTED" | "CANCELLED";

/** Java: web/dto/ApiError. `rule` is set for business-rule violations (e.g. NOTICE_PERIOD). */
export interface ApiError {
  rule?: string | null;
  message: string;
}

/** Java: web/dto/MeDto */
export interface MeDto {
  id: number;
  email: string;
  fullName: string;
  role: Role;
  teamId: number | null;
}

/** Java: web/dto/TeamDto */
export interface TeamDto {
  id: number;
  name: string;
  minStaff: number;
}

/** Java: web/dto/TeamRequest */
export interface TeamRequest {
  name: string;
  minStaff: number;
}

/** Java: web/dto/WorkingDayResponse */
export interface WorkingDayResponse {
  workingDays: number;
}
