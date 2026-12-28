import { ApiException, api, post } from "./client";
import type {
  ApproveRequest,
  CoverageDayDto,
  InboxItemDto,
  LeaveRequestDto,
  LeaveStatus,
  RejectRequest,
} from "./types";

const MOCK_DECIDED_AT = "2027-07-21T09:00:00";
const MOCK_MANAGER_NAME = "Nadia";

// Scenario 3 / Scenario 2 pending fixtures (Support team, viewer = manager Nadia or HR).
// justificationRef is filled only because the manager/HR may see it (contract D6).
const INITIAL_MOCK_INBOX: InboxItemDto[] = [
  {
    request: {
      id: 303,
      userId: 6,
      userFullName: "Paul",
      typeCode: "SICK",
      startDate: "2027-07-05",
      endDate: "2027-07-07",
      workingDays: 3,
      status: "PENDING",
      rejectionRule: null,
      decisionComment: null,
      decidedByName: null,
      decidedAt: null,
      submittedAt: "2027-07-05T08:00:00",
      justificationProvided: true,
      justificationRef: "CERT-2027-0705",
    },
    coverageAlerts: [],
  },
  {
    request: {
      id: 301,
      userId: 5,
      userFullName: "Sonia",
      typeCode: "PAID",
      startDate: "2027-07-28",
      endDate: "2027-08-02",
      workingDays: 4,
      status: "PENDING",
      rejectionRule: null,
      decisionComment: null,
      decidedByName: null,
      decidedAt: null,
      submittedAt: "2027-07-20T10:00:00",
      justificationProvided: false,
      justificationRef: null,
    },
    // Scenario 3: alerts on 28, 29, 30 Jul (3 present of 4 required), NOT on 2 Aug.
    coverageAlerts: [
      { date: "2027-07-28", present: 3, required: 4 },
      { date: "2027-07-29", present: 3, required: 4 },
      { date: "2027-07-30", present: 3, required: 4 },
    ],
  },
  {
    request: {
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
    coverageAlerts: [],
  },
];

let mockInbox: InboxItemDto[] = INITIAL_MOCK_INBOX.map(cloneInboxItem);

function cloneInboxItem(item: InboxItemDto): InboxItemDto {
  return {
    request: { ...item.request },
    coverageAlerts: item.coverageAlerts.map((d) => ({ ...d })),
  };
}

function mockCoverageMessage(days: CoverageDayDto[]): string {
  const dates = days.map((d) => `${d.date.slice(8, 10)}/${d.date.slice(5, 7)}`).join(", ");
  const first = days.at(0);
  const counts = first ? ` (${first.present} présents sur ${first.required} requis)` : "";
  return `Effectif minimum non respecté : ${dates}${counts}`;
}

function findMockInboxItem(id: number): InboxItemDto {
  const item = mockInbox.find((entry) => entry.request.id === id);
  if (!item) {
    throw new ApiException(404, { message: "Demande introuvable." });
  }
  return item;
}

function assertPending(item: InboxItemDto): void {
  if (item.request.status !== "PENDING") {
    throw new ApiException(409, { rule: null, message: "Cette demande a déjà été traitée." });
  }
}

function storeMockDecision(id: number, updated: LeaveRequestDto): void {
  mockInbox = mockInbox.map((entry) =>
    entry.request.id === id ? { request: { ...updated }, coverageAlerts: [] } : entry,
  );
}

/** GET /api/manager/requests?status= (manager: own team except self; HR: managers' requests). Defaults to PENDING. */
export async function inbox(status?: LeaveStatus): Promise<InboxItemDto[]> {
  if (import.meta.env.VITE_MOCK === "true") {
    const wanted = status ?? "PENDING";
    return mockInbox
      .filter((entry) => entry.request.status === wanted)
      .map(cloneInboxItem)
      .sort((a, b) => a.request.submittedAt.localeCompare(b.request.submittedAt));
  }
  const query = status === undefined ? "" : `?status=${encodeURIComponent(status)}`;
  return api<InboxItemDto[]>(`/api/manager/requests${query}`);
}

/**
 * POST /api/manager/requests/{id}/approve with `{ coverageConfirmed }`.
 * Mock returns 409 MIN_COVERAGE with `days` when alerts exist and coverageConfirmed is false,
 * and approves when called with coverageConfirmed = true (S2-22: approve(id, false) then approve(id, true)).
 */
export async function approve(id: number, coverageConfirmed = false): Promise<LeaveRequestDto> {
  if (import.meta.env.VITE_MOCK === "true") {
    const item = findMockInboxItem(id);
    assertPending(item);
    if (!coverageConfirmed && item.coverageAlerts.length > 0) {
      throw new ApiException(409, {
        rule: "MIN_COVERAGE",
        message: mockCoverageMessage(item.coverageAlerts),
        days: item.coverageAlerts.map((d) => ({ ...d })),
      });
    }
    const updated: LeaveRequestDto = {
      ...item.request,
      status: "APPROVED",
      decidedByName: MOCK_MANAGER_NAME,
      decidedAt: MOCK_DECIDED_AT,
    };
    storeMockDecision(id, updated);
    return { ...updated };
  }
  const body: ApproveRequest = { coverageConfirmed };
  return post<LeaveRequestDto>(`/api/manager/requests/${id}/approve`, body);
}

/** POST /api/manager/requests/{id}/reject with `{ comment }` (comment required, max 300 chars). */
export async function reject(id: number, comment: string): Promise<LeaveRequestDto> {
  if (import.meta.env.VITE_MOCK === "true") {
    if (comment.trim().length === 0 || comment.length > 300) {
      throw new ApiException(400, {
        rule: "VALIDATION",
        message: "Le motif du refus est obligatoire (300 caractères maximum).",
      });
    }
    const item = findMockInboxItem(id);
    assertPending(item);
    const updated: LeaveRequestDto = {
      ...item.request,
      status: "REJECTED",
      decisionComment: comment,
      decidedByName: MOCK_MANAGER_NAME,
      decidedAt: MOCK_DECIDED_AT,
    };
    storeMockDecision(id, updated);
    return { ...updated };
  }
  const body: RejectRequest = { comment };
  return post<LeaveRequestDto>(`/api/manager/requests/${id}/reject`, body);
}
