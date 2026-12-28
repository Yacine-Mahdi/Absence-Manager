import { ApiException, api, post } from "./client";
import type { NotificationDto } from "./types";

const MOCK_READ_AT = "2027-07-21T10:00:00";

// Never put justificationRef in payloads: notifications never carry justification references (contract section 5).
const INITIAL_MOCK_NOTIFICATIONS: NotificationDto[] = [
  {
    id: 3,
    type: "REQUEST_RECEIVED",
    payload: {
      requestId: 101,
      employeeName: "Léa",
      typeCode: "PAID",
      startDate: "2027-08-09",
      endDate: "2027-08-13",
    },
    createdAt: "2027-08-01T09:00:01",
    readAt: null,
  },
  {
    id: 2,
    type: "DECISION_MADE",
    payload: {
      requestId: 102,
      employeeName: "Léa",
      typeCode: "PAID",
      startDate: "2027-08-23",
      endDate: "2027-08-25",
      status: "APPROVED",
    },
    createdAt: "2027-07-20T10:00:00",
    readAt: null,
  },
  {
    id: 1,
    type: "REQUEST_CANCELLED",
    payload: {
      requestId: 201,
      employeeName: "Karim",
      typeCode: "PAID",
      startDate: "2027-08-06",
      endDate: "2027-08-10",
      status: "CANCELLED",
    },
    createdAt: "2027-07-10T11:00:00",
    readAt: "2027-07-10T12:00:00",
  },
];

let mockNotifications: NotificationDto[] = INITIAL_MOCK_NOTIFICATIONS.map((n) => ({
  ...n,
  payload: { ...n.payload },
}));

/** GET /api/notifications?unreadOnly=... (own notifications, newest first, max 50). */
export async function listNotifications(unreadOnly = false): Promise<NotificationDto[]> {
  if (import.meta.env.VITE_MOCK === "true") {
    return mockNotifications
      .filter((n) => !unreadOnly || n.readAt === null)
      .map((n) => ({ ...n, payload: { ...n.payload } }))
      .sort((a, b) => b.createdAt.localeCompare(a.createdAt))
      .slice(0, 50);
  }
  return api<NotificationDto[]>(`/api/notifications?unreadOnly=${unreadOnly}`);
}

/** POST /api/notifications/{id}/read (204 on success, 404 if not found or not yours). */
export async function markNotificationRead(id: number): Promise<void> {
  if (import.meta.env.VITE_MOCK === "true") {
    const found = mockNotifications.find((n) => n.id === id);
    if (!found) {
      throw new ApiException(404, { message: "Notification introuvable." });
    }
    if (found.readAt === null) {
      found.readAt = MOCK_READ_AT;
    }
    return;
  }
  return post<void>(`/api/notifications/${id}/read`);
}

/** POST /api/notifications/read-all (204 on success). */
export async function markAllNotificationsRead(): Promise<void> {
  if (import.meta.env.VITE_MOCK === "true") {
    for (const n of mockNotifications) {
      if (n.readAt === null) n.readAt = MOCK_READ_AT;
    }
    return;
  }
  return post<void>("/api/notifications/read-all");
}
