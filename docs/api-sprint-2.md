# API contract for Sprint 2

Written for S2-02. **Every Java DTO below has a TypeScript twin; copy both exactly.** If you need to change something, edit this file in a PR first, then code.
Base rules: all URLs start with `/api`; JSON only; dates are ISO strings (`"2027-08-09"`), date-times are ISO local (`"2027-06-01T09:00:00"`); balances are JSON numbers (one decimal); every POST needs the CSRF header (already done by `client.ts`); user-visible messages are in French.

## 0. Decisions accepted by this contract (D1 to D10)

| ID | Decision |
|---|---|
| D1 | A request refused at entry is **saved** (status `REJECTED`, `rejection_rule` set, one `conflict_log` row per violation) and the API answers **422** with the `requestId`. |
| D2 | Overlap looks only at the user's `PENDING` and `APPROVED` requests. |
| D3 | Coverage is checked **at decision time**. The inbox shows alerts in advance; approving a request with alerts needs `coverageConfirmed: true`. |
| D4 | Only `APPROVED` absences reduce coverage. Team size includes the manager. |
| D5 | HR cannot submit requests (403). A manager's request is approved by HR. Nobody approves their own request. |
| D6 | `justificationRef` is returned to HR, the team manager and the requester. Never to colleagues. |
| D7 | Cancel: the requester, or HR. Allowed for `PENDING`, or `APPROVED` that has not started. |
| D8 | Paid balance is deducted at approval, rechecked at approval; the amount is stored in `balance_deducted_days`; cancel restores exactly that. |
| D9 | Testcontainers (MySQL) is added as a test-scope dependency. |
| D10 | Notifications by polling (30 s) in Sprint 2; mails go through the outbox and never contain a justification reference. |

## 1. Errors (one format for everything)

The existing record stays: `ApiError(String rule, String message)`, TypeScript `ApiError { rule?: string; message: string }`. Two **supersets** (the same JSON plus extra fields) are added; they are never used for anything else.

| HTTP | When | Body |
|---|---|---|
| 400 | invalid input (blank field, end before start, no working day in the range) | `{ "rule": "VALIDATION", "message": "..." }` |
| 401 | not logged in | `{ "message": "Not authenticated" }` |
| 403 | role not allowed, or self-approval | `{ "rule": null, "message": "..." }`; self-approval: `{ "rule": "SELF_APPROVAL", "message": "Un manager ne peut pas valider sa propre demande" }` |
| 404 | not found **or not yours to see** (existence is never leaked) | `{ "message": "..." }` |
| 409 | state conflict (already decided, already cancelled, balance too low at approval) | `{ "rule": null or "INSUFFICIENT_BALANCE", "message": "..." }` |
| 409 | coverage alert at approval (`coverageConfirmed` was false) | `CoverageAlertError` below |
| 422 | request refused at entry by a business rule (it was saved) | `RuleViolationError` below |

Rule codes: `NOTICE_PERIOD`, `MAX_DURATION`, `INSUFFICIENT_BALANCE`, `OVERLAP`, `MISSING_JUSTIFICATION` (blocking, 422), `MIN_COVERAGE` (alert, 409), `SELF_APPROVAL` (403).

```java
public record ViolationDto(String rule, String message) {}
public record RuleViolationError(String rule, String message, Long requestId, List<ViolationDto> violations) {}
// rule/message = the first violation; violations = all of them
public record CoverageDayDto(LocalDate date, int present, int required) {}
public record CoverageAlertError(String rule, String message, List<CoverageDayDto> days) {} // rule = "MIN_COVERAGE"
```
```ts
export interface ViolationDto { rule: string; message: string }
export interface CoverageDayDto { date: string; present: number; required: number }
// ApiError is EXTENDED (all new fields optional):
export interface ApiError {
  rule?: string | null;
  message: string;
  requestId?: number;               // 422
  violations?: ViolationDto[];      // 422
  days?: CoverageDayDto[];          // 409 MIN_COVERAGE
}
```
Example 422 (Paul asks 9 days with balance 5):
```json
{ "rule": "INSUFFICIENT_BALANCE", "message": "Solde insuffisant : 5 jours disponibles, 9 demandés", "requestId": 42,
  "violations": [ { "rule": "INSUFFICIENT_BALANCE", "message": "Solde insuffisant : 5 jours disponibles, 9 demandés" } ] }
```
Example 409 coverage alert (Sonia, Scenario 3):
```json
{ "rule": "MIN_COVERAGE", "message": "Effectif minimum non respecté : 28/07, 29/07, 30/07 (3 présents sur 4 requis)",
  "days": [ { "date": "2027-07-28", "present": 3, "required": 4 },
            { "date": "2027-07-29", "present": 3, "required": 4 },
            { "date": "2027-07-30", "present": 3, "required": 4 } ] }
```

## 2. Shared types

Java enum `RequestStatus {PENDING, APPROVED, REJECTED, CANCELLED}`. In TypeScript use the **existing** `LeaveStatus` union. The existing TS union `LeaveType` (`"PAID" | ... | "ABSENT"`) is kept for type codes; `"ABSENT"` is what colleagues see instead of a confidential type. The new type-policy interface is therefore called **`LeaveTypeDto`**.

```java
public record LeaveTypeDto(String code, boolean deductsBalance, boolean requiresJustification,
                           int noticeDays, Integer maxConsecutiveWorkingDays, boolean confidential) {}

public record LeaveRequestCreate(
    @NotBlank String typeCode, @NotNull LocalDate startDate, @NotNull LocalDate endDate,
    boolean justificationProvided, @Size(max = 200) String justificationRef) {}

public record LeaveRequestDto(
    Long id, Long userId, String userFullName, String typeCode,
    LocalDate startDate, LocalDate endDate, int workingDays, RequestStatus status,
    String rejectionRule,            // null unless REJECTED at entry
    String decisionComment,          // manager's comment on reject, else null
    String decidedByName, LocalDateTime decidedAt,
    LocalDateTime submittedAt,
    boolean justificationProvided,
    String justificationRef) {}      // null for viewers who may not see it (D6)

public record InboxItemDto(LeaveRequestDto request, List<CoverageDayDto> coverageAlerts) {}

public record ApproveRequest(boolean coverageConfirmed) {}
public record RejectRequest(@NotBlank @Size(max = 300) String comment) {}

public record TeamAbsenceDto(Long requestId, Long userId, String userFullName, LocalDate day,
                             String typeCode,   // "ABSENT" for colleagues when the type is confidential
                             RequestStatus status) {}  // always APPROVED (absence_days only has approved days)

public record NotificationDto(Long id, String type, Map<String, Object> payload, LocalDateTime createdAt, LocalDateTime readAt) {}
```
```ts
export interface LeaveTypeDto { code: LeaveType; deductsBalance: boolean; requiresJustification: boolean;
  noticeDays: number; maxConsecutiveWorkingDays: number | null; confidential: boolean }
export interface LeaveRequestCreate { typeCode: LeaveType; startDate: string; endDate: string;
  justificationProvided: boolean; justificationRef: string | null }
export interface LeaveRequestDto { id: number; userId: number; userFullName: string; typeCode: LeaveType;
  startDate: string; endDate: string; workingDays: number; status: LeaveStatus;
  rejectionRule: string | null; decisionComment: string | null;
  decidedByName: string | null; decidedAt: string | null; submittedAt: string;
  justificationProvided: boolean; justificationRef: string | null }
export interface InboxItemDto { request: LeaveRequestDto; coverageAlerts: CoverageDayDto[] }
export interface ApproveRequest { coverageConfirmed: boolean }
export interface RejectRequest { comment: string }
export interface TeamAbsenceDto { requestId: number; userId: number; userFullName: string; day: string;
  typeCode: LeaveType; status: LeaveStatus }
export type NotificationType = "REQUEST_RECEIVED" | "DECISION_MADE" | "REQUEST_CANCELLED";
export interface NotificationDto { id: number; type: NotificationType; payload: NotificationPayload;
  createdAt: string; readAt: string | null }
export interface NotificationPayload { requestId: number; employeeName: string; typeCode: LeaveType;
  startDate: string; endDate: string; status?: LeaveStatus; comment?: string }
```
French labels of the type codes live in ONE frontend map (`leaveTypeLabel(code)`, in `api/leaveTypes.ts`): PAID "Congé payé", UNPAID "Congé sans solde", SICK "Maladie", BIRTH "Naissance", BEREAVEMENT "Décès", ABSENT "Absent".

## 3. Endpoints

Roles: **E** employee, **M** manager, **H** HR. "Own" = the caller's own data. Anything else not listed stays denied.

| # | Method and URL | Who | Request | Success | Errors |
|---|---|---|---|---|---|
| 1 | `GET /api/leave-types` | E M H | none | 200 `LeaveTypeDto[]` | |
| 2 | `POST /api/requests` | E M | `LeaveRequestCreate` | 201 `LeaveRequestDto` (PENDING) | 400, 403 (HR), **422** `RuleViolationError` |
| 3 | `GET /api/requests/mine?status=` | E M | status optional | 200 `LeaveRequestDto[]`, newest first | |
| 4 | `GET /api/requests/{id}` | requester, their team manager, H | none | 200 `LeaveRequestDto` | 404 |
| 5 | `POST /api/requests/{id}/cancel` | requester, H | none | 200 `LeaveRequestDto` (CANCELLED) | 404, 409 |
| 6 | `GET /api/manager/requests?status=PENDING` | M (own team, not own requests), H (requests of managers) | status optional, default PENDING | 200 `InboxItemDto[]`, oldest first | |
| 7 | `POST /api/manager/requests/{id}/approve` | M of the team, H | `ApproveRequest` | 200 `LeaveRequestDto` (APPROVED) | 403 SELF_APPROVAL, 404, 409 (state, balance), **409 MIN_COVERAGE** |
| 8 | `POST /api/manager/requests/{id}/reject` | M of the team, H | `RejectRequest` | 200 `LeaveRequestDto` (REJECTED, `decisionComment` set) | 400, 403, 404, 409 |
| 9 | `GET /api/team/absences?from=&to=&teamId=` | E M H (`teamId` only for H; others get their own team) | `from`, `to` ISO dates, max 92 days | 200 `TeamAbsenceDto[]` ordered by day | 400 |
| 10 | `GET /api/notifications?unreadOnly=true` | E M H (own) | | 200 `NotificationDto[]`, newest first, max 50 | |
| 11 | `POST /api/notifications/{id}/read` | own | none | 204 | 404 |
| 12 | `POST /api/notifications/read-all` | own | none | 204 | |
| 13 | `PATCH /api/hr/users/{id}/active` | H | `{ "active": false }` | 200 `UserDto` | 404, 409 (last HR; see S2-04) |
| 14 | `GET /api/auth/me` (existing) | any | | 200 `MeDto` **plus** `paidLeaveBalance` | |
| 15 | `POST /api/manager/optimization` | M (own team), H (`teamId` required) | `OptimizationRequest` | 200 `OptimizationResultDto` (proposal, nothing decided yet) | 400, 404 |
| 16 | `POST /api/manager/optimization/{runId}/apply` | M of the team, H | none | 200 `OptimizationResultDto` (`applied: true`): granted requests APPROVED, the others REJECTED | 404, 409 (already applied, or the pending requests changed: run again) |
| 17 | `GET /api/manager/stats?month=YYYY-MM&teamId=` | M (own team), H (`teamId` required) | `month`, e.g. `2027-07` | 200 `TeamStatsDto` | 400, 404 |

**Optimization (Scenarios 5 and 7)**
Candidates are the PENDING requests of the team that overlap the window (not the caller's own; for a manager, not another manager's).
Score = 5 x rotation + min(seniority, 10); rotation = 1 when the employee has no approved absence day in the same month last year.
Greedy grants by score (ties: earlier submission) while the minimum staff holds every day; FIFO grants by arrival with the same check. Value = sum(score x working days).
```java
public record OptimizationRequest(Long teamId, @NotNull LocalDate windowStart, @NotNull LocalDate windowEnd) {}
public record OptimizationItemDto(Long requestId, String employeeName, String typeCode, LocalDate startDate, LocalDate endDate,
        int workingDays, boolean rotation, int seniorityYears, int score, boolean granted, boolean fifoGranted) {}
public record OptimizationResultDto(Long runId, Long teamId, LocalDate windowStart, LocalDate windowEnd,
        int totalValue, int fifoValue, boolean applied, List<OptimizationItemDto> items) {}
```
```ts
export interface OptimizationRequest { teamId: number | null; windowStart: string; windowEnd: string }
export interface OptimizationItemDto { requestId: number; employeeName: string; typeCode: LeaveType; startDate: string; endDate: string;
  workingDays: number; rotation: boolean; seniorityYears: number; score: number; granted: boolean; fifoGranted: boolean }
export interface OptimizationResultDto { runId: number; teamId: number; windowStart: string; windowEnd: string;
  totalValue: number; fifoValue: number; applied: boolean; items: OptimizationItemDto[] }
```
Items are sorted by score, highest first.

**Statistics (Scenario 6)**
Counts come from `absence_days` (approved working days only). `absenceRate` is a percentage with one decimal: absent days / (team size including the manager x working days of the month). `conflicts` counts `conflict_log` rows of the team detected that month.
```java
public record TypeDaysDto(String typeCode, int days) {}
public record EmployeeStatsDto(Long userId, String fullName, int absentDays, int paidDays, BigDecimal paidLeaveBalance) {}
public record TeamStatsDto(Long teamId, String teamName, String month, int teamSize, int workingDays,
        int absentDays, double absenceRate, int conflicts, List<TypeDaysDto> byType, List<EmployeeStatsDto> employees) {}
```
```ts
export interface TypeDaysDto { typeCode: LeaveType; days: number }
export interface EmployeeStatsDto { userId: number; fullName: string; absentDays: number; paidDays: number; paidLeaveBalance: number | null }
export interface TeamStatsDto { teamId: number; teamName: string; month: string; teamSize: number; workingDays: number;
  absentDays: number; absenceRate: number; conflicts: number; byType: TypeDaysDto[]; employees: EmployeeStatsDto[] }
```

Existing and unchanged: `GET /api/working-days?start&end`, `GET /api/holidays`, the HR teams/users/holidays endpoints.

**Changes to existing DTOs**
```java
public record MeDto(Long id, String email, String fullName, String role, Long teamId, BigDecimal paidLeaveBalance) {}
// UserDto gets: boolean active
```
```ts
// MeDto: add  paidLeaveBalance: number | null    (null for HR)
// UserDto: add  active: boolean
```
Changing a record's constructor breaks every `new MeDto(...)` / `new UserDto(...)` call and test: the owner of S2-09 (`MeDto`) and S2-04 (`UserDto`) fixes them in the same PR.

## 4. Rules the API enforces (server side only)

| Rule | Where | Status |
|---|---|---|
| `end >= start`, at least one working day in the range, type exists | submit | 400 |
| Max 15 working days for PAID | submit | 422 `MAX_DURATION` |
| Notice 7 calendar days for PAID only (`leave_types.notice_days`) | submit | 422 `NOTICE_PERIOD` |
| Balance: working days <= `paid_leave_balance` for types that deduct | submit and approve | 422 / 409 `INSUFFICIENT_BALANCE` |
| No overlap with own PENDING/APPROVED request | submit | 422 `OVERLAP` |
| SICK, BIRTH, BEREAVEMENT need `justificationProvided = true` and a non-blank reference | submit | 422 `MISSING_JUSTIFICATION` |
| Coverage below the team minimum on any requested day | approve | 409 `MIN_COVERAGE` (alert; repeat with `coverageConfirmed: true`) |
| No self-approval; manager requests approved by HR | approve | 403 `SELF_APPROVAL` |
| A decided request cannot be decided again | approve, reject | 409 |

## 5. What each side may assume

- **Frontend:** can build every page from this file with mock data (`VITE_MOCK`), before any endpoint exists. `workingDays` and balances shown while typing the form are hints; the server recomputes everything.
- **Backend:** returns exactly these shapes. A field that is not in this file is not added without a PR to this file.
- **Visibility:** `justificationRef` is `null` for colleagues and absent from mails and notifications; `TeamAbsenceDto.typeCode` is `"ABSENT"` for colleagues when the type is confidential. Manager, HR and the absent employee themselves get real values.
- **Handoffs and ownership:** see section 3 of `docs/sprint-2.md`.
