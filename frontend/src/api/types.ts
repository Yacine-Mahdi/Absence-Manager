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
  
export interface Holiday {
    date: string;
    label: string;
}
/** Java: web/dto/UserDto */
export interface UserDto {
  id: number;
  email: string;
  fullName: string;
  role: Role;
  teamId: number | null;
  hireDate: string;
  paidLeaveBalance: number;
  active: boolean;
  seniorityYears: number;
}

/** Java: web/dto/UserCreateRequest */
export interface UserCreateRequest {
  email: string;
  fullName: string;
  password: string;
  role: Role;
  teamId: number | null;
  hireDate: string;
  paidLeaveBalance: number;
}

/** Java: web/dto/UserUpdateRequest */
export interface UserUpdateRequest {
  email: string;
  fullName: string;
  password?: string | null;
  role: Role;
  teamId: number | null;
  hireDate: string;
  paidLeaveBalance: number;
}

/** Java: web/dto/HolidayDto */
export interface HolidayDto {
  date: string;
  label: string;
}

/** Java: web/dto/HolidayRequest */
export interface HolidayRequest {
  date: string;
  label: string;
}

/** Java: web/dto/UserActiveRequest */
export interface UserActiveRequest {
  active: boolean;
}
