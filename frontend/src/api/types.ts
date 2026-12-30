// Every Java DTO record has a matching interface here.
// Change both in the SAME pull request.

export type Role = "EMPLOYEE" | "MANAGER" | "HR";
export type LeaveType = "PAID" | "UNPAID" | "SICK" | "BIRTH" | "BEREAVEMENT" | "ABSENT";
export type LeaveStatus = "PENDING" | "APPROVED" | "REJECTED" | "CANCELLED";

/** Java: web/dto/ApiError. `rule` is set for business-rule violations (e.g. NOTICE_PERIOD). */
export interface ApiError {
  rule?: string | null;
  message: string;
  requestId?: number;
  violations?: ViolationDto[];
  days?: CoverageDayDto[];
}

/** Java: web/dto/MeDto (`paidLeaveBalance` added by S2-09, null for HR) */
export interface MeDto {
  id: number;
  email: string;
  fullName: string;
  role: Role;
  teamId: number | null;
  paidLeaveBalance: number | null;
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

// S2-19 DTOs (docs/api-sprint-2.md section 2)

/** Java: web/dto/ViolationDto */
export interface ViolationDto {
  rule: string;
  message: string;
}

/** Java: web/dto/CoverageDayDto */
export interface CoverageDayDto {
  date: string;
  present: number;
  required: number;
}

/** Java: web/dto/LeaveTypeDto (NOT the LeaveType union) */
export interface LeaveTypeDto {
  code: LeaveType;
  deductsBalance: boolean;
  requiresJustification: boolean;
  noticeDays: number;
  maxConsecutiveWorkingDays: number | null;
  confidential: boolean;
}

/** Java: web/dto/LeaveRequestCreate */
export interface LeaveRequestCreate {
  typeCode: LeaveType;
  startDate: string;
  endDate: string;
  justificationProvided: boolean;
  justificationRef: string | null;
}

/** Java: web/dto/LeaveRequestDto */
export interface LeaveRequestDto {
  id: number;
  userId: number;
  userFullName: string;
  typeCode: LeaveType;
  startDate: string;
  endDate: string;
  workingDays: number;
  status: LeaveStatus;
  rejectionRule: string | null;
  decisionComment: string | null;
  decidedByName: string | null;
  decidedAt: string | null;
  submittedAt: string;
  justificationProvided: boolean;
  justificationRef: string | null;
}

/** Java: web/dto/InboxItemDto */
export interface InboxItemDto {
  request: LeaveRequestDto;
  coverageAlerts: CoverageDayDto[];
}

/** Java: web/dto/ApproveRequest */
export interface ApproveRequest {
  coverageConfirmed: boolean;
}

/** Java: web/dto/RejectRequest */
export interface RejectRequest {
  comment: string;
}

/** Java: web/dto/TeamAbsenceDto */
export interface TeamAbsenceDto {
  requestId: number;
  userId: number;
  userFullName: string;
  day: string;
  typeCode: LeaveType;
  status: LeaveStatus;
}

export type NotificationType = "REQUEST_RECEIVED" | "DECISION_MADE" | "REQUEST_CANCELLED";

/** Java: web/dto/NotificationDto (type/payload narrowed per contract section 2) */
export interface NotificationDto {
  id: number;
  type: NotificationType;
  payload: NotificationPayload;
  createdAt: string;
  readAt: string | null;
}

/** Shape of the JSON `payload` column in NotificationDto (docs/api-sprint-2.md section 2). */
export interface NotificationPayload {
  requestId: number;
  employeeName: string;
  typeCode: LeaveType;
  startDate: string;
  endDate: string;
  status?: LeaveStatus;
  comment?: string;
}

/** Java: web/dto/UserActiveRequest */
export interface UserActiveRequest {
  active: boolean;
}

// ===== Optimization (Scenarios 5 and 7) =====

/** Java: web/dto/OptimizationRequest */
export interface OptimizationRequest {
  teamId: number | null;
  windowStart: string;
  windowEnd: string;
}

/** Java: web/dto/OptimizationItemDto */
export interface OptimizationItemDto {
  requestId: number;
  employeeName: string;
  typeCode: LeaveType;
  startDate: string;
  endDate: string;
  workingDays: number;
  rotation: boolean;
  seniorityYears: number;
  score: number;
  granted: boolean;
  fifoGranted: boolean;
}

/** Java: web/dto/OptimizationResultDto */
export interface OptimizationResultDto {
  runId: number;
  teamId: number;
  windowStart: string;
  windowEnd: string;
  totalValue: number;
  fifoValue: number;
  applied: boolean;
  items: OptimizationItemDto[];
}

// ===== Statistics (Scenario 6) =====

/** Java: web/dto/TypeDaysDto */
export interface TypeDaysDto {
  typeCode: LeaveType;
  days: number;
}

/** Java: web/dto/EmployeeStatsDto */
export interface EmployeeStatsDto {
  userId: number;
  fullName: string;
  absentDays: number;
  paidDays: number;
  paidLeaveBalance: number | null;
}

/** Java: web/dto/TeamStatsDto */
export interface TeamStatsDto {
  teamId: number;
  teamName: string;
  month: string;
  teamSize: number;
  workingDays: number;
  absentDays: number;
  absenceRate: number;
  conflicts: number;
  byType: TypeDaysDto[];
  employees: EmployeeStatsDto[];
}
