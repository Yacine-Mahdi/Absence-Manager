import { ApiException, api, post } from "./client";
import type {
  LeaveRequestCreate,
  LeaveRequestDto,
  LeaveStatus,
  LeaveType,
  TeamAbsenceDto,
} from "./types";

const JUSTIFICATION_TYPES: readonly LeaveType[] = ["SICK", "BIRTH", "BEREAVEMENT"];
// Static fixture value only: the server computes the real count on non-mock calls.
const MOCK_CREATED_WORKING_DAYS = 4;

// In-memory mock state so create -> myRequests -> cancelRequest behave like the API in mock mode.
// Mock 422 refusals are NOT added here, matching the "aucune demande enregistrée" note in mock mode.
const INITIAL_MOCK_REQUESTS: LeaveRequestDto[] = [
  {
    id: 101,
    userId: 3,
    userFullName: "Léa",
    typeCode: "PAID",
    startDate: "2027-08-09",
    endDate: "2027-08-13",
    workingDays: 4,
    status: "PENDING",
    rejectionRule: null,
    decisionComment: null,
    decidedByName: null,
    decidedAt: null,
    submittedAt: "2027-08-01T09:00:00",
    justificationProvided: false,
    justificationRef: null,
  },
  {
    id: 102,
    userId: 3,
    userFullName: "Léa",
    typeCode: "PAID",
    startDate: "2027-08-23",
    endDate: "2027-08-25",
    workingDays: 3,
    status: "APPROVED",
    rejectionRule: null,
    decisionComment: null,
    decidedByName: "Nadia",
    decidedAt: "2027-07-20T10:00:00",
    submittedAt: "2027-07-18T09:30:00",
    justificationProvided: false,
    justificationRef: null,
  },
  {
    id: 103,
    userId: 3,
    userFullName: "Léa",
    typeCode: "PAID",
    startDate: "2027-08-09",
    endDate: "2027-08-20",
    workingDays: 9,
    status: "REJECTED",
    rejectionRule: "INSUFFICIENT_BALANCE",
    decisionComment: null,
    decidedByName: null,
    decidedAt: null,
    submittedAt: "2027-07-28T15:00:00",
    justificationProvided: false,
    justificationRef: null,
  },
  {
    id: 104,
    userId: 3,
    userFullName: "Léa",
    typeCode: "UNPAID",
    startDate: "2027-09-06",
    endDate: "2027-09-10",
    workingDays: 5,
    status: "REJECTED",
    rejectionRule: null,
    decisionComment: "Effectif insuffisant sur cette période.",
    decidedByName: "Nadia",
    decidedAt: "2027-08-25T11:00:00",
    submittedAt: "2027-08-24T10:00:00",
    justificationProvided: false,
    justificationRef: null,
  },
  {
    id: 105,
    userId: 3,
    userFullName: "Léa",
    typeCode: "PAID",
    startDate: "2027-10-04",
    endDate: "2027-10-08",
    workingDays: 5,
    status: "CANCELLED",
    rejectionRule: null,
    decisionComment: null,
    decidedByName: "Nadia",
    decidedAt: "2027-09-01T09:00:00",
    submittedAt: "2027-08-30T09:00:00",
    justificationProvided: false,
    justificationRef: null,
  },
];

let mockRequests: LeaveRequestDto[] = INITIAL_MOCK_REQUESTS.map((r) => ({ ...r }));

// All statuses in absence_days are APPROVED; a confidential type is masked to "ABSENT" for colleagues.
const MOCK_TEAM_ABSENCES: TeamAbsenceDto[] = [
  { requestId: 201, userId: 4, userFullName: "Karim", day: "2027-07-26", typeCode: "PAID", status: "APPROVED" },
  { requestId: 201, userId: 4, userFullName: "Karim", day: "2027-07-27", typeCode: "PAID", status: "APPROVED" },
  { requestId: 201, userId: 4, userFullName: "Karim", day: "2027-07-28", typeCode: "PAID", status: "APPROVED" },
  { requestId: 201, userId: 4, userFullName: "Karim", day: "2027-07-29", typeCode: "PAID", status: "APPROVED" },
  { requestId: 201, userId: 4, userFullName: "Karim", day: "2027-07-30", typeCode: "PAID", status: "APPROVED" },
  { requestId: 202, userId: 3, userFullName: "Léa", day: "2027-08-09", typeCode: "PAID", status: "APPROVED" },
  { requestId: 202, userId: 3, userFullName: "Léa", day: "2027-08-10", typeCode: "PAID", status: "APPROVED" },
  { requestId: 202, userId: 3, userFullName: "Léa", day: "2027-08-11", typeCode: "PAID", status: "APPROVED" },
  { requestId: 202, userId: 3, userFullName: "Léa", day: "2027-08-12", typeCode: "PAID", status: "APPROVED" },
  // Colleague-masked fixture (D6): SICK is confidential, so typeCode is "ABSENT" and there is no reference.
  { requestId: 203, userId: 6, userFullName: "Paul", day: "2027-08-10", typeCode: "ABSENT", status: "APPROVED" },
];

function mockRequestId(request: LeaveRequestCreate): number {
  let hash = 0;
  const key = `${request.typeCode}|${request.startDate}|${request.endDate}|${request.justificationRef ?? ""}`;
  for (let i = 0; i < key.length; i += 1) {
    hash = (hash * 31 + key.charCodeAt(i)) % 100000;
  }
  return 1000 + hash;
}

function mockRuleError(rule: string, message: string, requestId: number): ApiException {
  return new ApiException(422, {
    rule,
    message,
    requestId,
    violations: [{ rule, message }],
  });
}

/** Mock-only 422 fixtures for manual testing of the blocking rule codes. */
async function mockCreateRequest(request: LeaveRequestCreate): Promise<LeaveRequestDto> {
  const requestId = mockRequestId(request);

  if (request.typeCode === "PAID" && request.startDate === "2027-06-01" && request.endDate === "2027-06-05") {
    throw mockRuleError(
      "NOTICE_PERIOD",
      "Le délai de préavis requis pour ce type de congé n'est pas respecté.",
      requestId,
    );
  }

  if (request.typeCode === "PAID" && request.startDate === "2027-07-01" && request.endDate === "2027-07-23") {
    throw mockRuleError(
      "MAX_DURATION",
      "La durée maximale autorisée pour ce type de congé est dépassée.",
      requestId,
    );
  }

  if (request.typeCode === "PAID" && request.startDate === "2027-08-09" && request.endDate === "2027-08-20") {
    throw mockRuleError(
      "INSUFFICIENT_BALANCE",
      "Solde insuffisant : 5 jours disponibles, 9 demandés",
      requestId,
    );
  }

  if (request.typeCode === "PAID" && request.startDate === "2027-08-12" && request.endDate === "2027-08-16") {
    throw mockRuleError(
      "OVERLAP",
      "Cette demande chevauche une demande existante en attente ou approuvée.",
      requestId,
    );
  }

  if (
    JUSTIFICATION_TYPES.includes(request.typeCode) &&
    (!request.justificationProvided || request.justificationRef === null || request.justificationRef.trim() === "")
  ) {
    throw mockRuleError(
      "MISSING_JUSTIFICATION",
      "Un justificatif est requis pour ce type d'absence.",
      requestId,
    );
  }

  const created: LeaveRequestDto = {
    id: requestId,
    userId: 3,
    userFullName: "Léa",
    typeCode: request.typeCode,
    startDate: request.startDate,
    endDate: request.endDate,
    workingDays: MOCK_CREATED_WORKING_DAYS,
    status: "PENDING",
    rejectionRule: null,
    decisionComment: null,
    decidedByName: null,
    decidedAt: null,
    submittedAt: "2026-12-28T10:00:00",
    justificationProvided: request.justificationProvided,
    justificationRef: request.justificationRef,
  };
  mockRequests = [created, ...mockRequests];
  return { ...created };
}

/** POST /api/requests (201 LeaveRequestDto; 422 RuleViolationError when refused at entry). */
export async function createRequest(request: LeaveRequestCreate): Promise<LeaveRequestDto> {
  if (import.meta.env.VITE_MOCK === "true") {
    return mockCreateRequest(request);
  }
  return post<LeaveRequestDto>("/api/requests", request);
}

/** GET /api/requests/mine?status= (caller's own requests, newest first). */
export async function myRequests(status?: LeaveStatus): Promise<LeaveRequestDto[]> {
  if (import.meta.env.VITE_MOCK === "true") {
    return mockRequests
      .filter((r) => status === undefined || r.status === status)
      .map((r) => ({ ...r }))
      .sort((a, b) => b.submittedAt.localeCompare(a.submittedAt));
  }
  const query = status === undefined ? "" : `?status=${encodeURIComponent(status)}`;
  return api<LeaveRequestDto[]>(`/api/requests/mine${query}`);
}

/** POST /api/requests/{id}/cancel (200 LeaveRequestDto CANCELLED; 404/409 on invalid state). */
export async function cancelRequest(id: number): Promise<LeaveRequestDto> {
  if (import.meta.env.VITE_MOCK === "true") {
    const found = mockRequests.find((r) => r.id === id);
    if (!found) {
      throw new ApiException(404, { message: "Demande introuvable." });
    }
    if (found.status === "CANCELLED") {
      throw new ApiException(409, { rule: null, message: "Cette demande est déjà annulée." });
    }
    if (found.status === "REJECTED") {
      throw new ApiException(409, { rule: null, message: "Une demande refusée ne peut pas être annulée." });
    }
    const updated: LeaveRequestDto = { ...found, status: "CANCELLED" };
    mockRequests = mockRequests.map((r) => (r.id === id ? updated : r));
    return { ...updated };
  }
  return post<LeaveRequestDto>(`/api/requests/${id}/cancel`);
}

/**
 * GET /api/team/absences?from=&to=&teamId= (approved days in [from, to], ordered by day).
 * `teamId` is only for HR; mock fixtures are always the Support team.
 */
export async function teamAbsences(from: string, to: string, teamId?: number): Promise<TeamAbsenceDto[]> {
  if (import.meta.env.VITE_MOCK === "true") {
    return MOCK_TEAM_ABSENCES
      .filter((a) => a.day >= from && a.day <= to)
      .map((a) => ({ ...a }))
      .sort((a, b) => a.day.localeCompare(b.day));
  }
  const params = new URLSearchParams({ from, to });
  if (teamId !== undefined) params.set("teamId", String(teamId));
  return api<TeamAbsenceDto[]>(`/api/team/absences?${params.toString()}`);
}
