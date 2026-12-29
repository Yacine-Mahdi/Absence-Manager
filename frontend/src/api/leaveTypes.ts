import { api } from "./client";
import type { LeaveType, LeaveTypeDto } from "./types";

const LEAVE_TYPE_LABELS: Record<LeaveType, string> = {
  PAID: "Congé payé",
  UNPAID: "Congé sans solde",
  SICK: "Maladie",
  BIRTH: "Naissance",
  BEREAVEMENT: "Décès",
  ABSENT: "Absent",
};

const MOCK_LEAVE_TYPES: LeaveTypeDto[] = [
  { code: "PAID", deductsBalance: true, requiresJustification: false, noticeDays: 7, maxConsecutiveWorkingDays: 15, confidential: false },
  { code: "UNPAID", deductsBalance: false, requiresJustification: false, noticeDays: 0, maxConsecutiveWorkingDays: null, confidential: false },
  { code: "SICK", deductsBalance: false, requiresJustification: true, noticeDays: 0, maxConsecutiveWorkingDays: null, confidential: true },
  { code: "BIRTH", deductsBalance: false, requiresJustification: true, noticeDays: 0, maxConsecutiveWorkingDays: null, confidential: true },
  { code: "BEREAVEMENT", deductsBalance: false, requiresJustification: true, noticeDays: 0, maxConsecutiveWorkingDays: null, confidential: true },
];

export function leaveTypeLabel(code: LeaveType): string {
  return LEAVE_TYPE_LABELS[code];
}

export async function listLeaveTypes(): Promise<LeaveTypeDto[]> {
  if (import.meta.env.VITE_MOCK === "true") {
    return MOCK_LEAVE_TYPES.map((t) => ({ ...t }));
  }
  return api<LeaveTypeDto[]>("/api/leave-types");
}
