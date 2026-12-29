# Project: Absence & Leave Management (mini-project "Sujet1")

Web app for employees, managers and HR. Graded on 7 scripted scenarios
(see docs/scenarios.md). Business rules, conflict detection and the optimizer
matter most. ML (FastAPI) is optional and built last.

## Stack (final, do not suggest alternatives)
- Backend: Java 25, Spring Boot 3.5, Maven, Spring Security (session cookie login + CSRF, BCrypt)
- Data: MySQL 8, Flyway migrations, Spring Data JPA for simple CRUD,
  JdbcTemplate/native SQL for coverage and statistics queries
- Frontend: TypeScript (strict) + Vite (package manager: pnpm, never npm or yarn), multi-page, vanilla DOM, plain CSS,
  FullCalendar, Chart.js
- Tests: JUnit 5, Spring Boot Test, Testcontainers MySQL for integration and scenario tests (test scope only, added in Sprint 2 task S2-03)
- File storage: RustFS (S3-compatible) through the AWS SDK v2 S3 client, behind the `FileStorage` interface
- Planning in ClickUp, code in GitHub (branch/PR names include the task ID CU-xxxx)

## Do NOT add
Lombok, MapStruct, Thymeleaf, React/Vue/Angular, Tailwind, Bootstrap, Shadow DOM,
JWT, microservices. Ask before adding any library or dependency.

## Architecture rules
- Package layout: web (controllers in `web/controller`, records in `web/dto`, `GlobalExceptionHandler` in `web`) -> service -> repository; domain is plain Java.
- `domain/` has NO Spring or JPA annotations: WorkingDayCalculator, rule classes,
  coverage logic, GreedyOptimizer, FifoBaseline, alternative-dates search.
- Never return JPA entities from controllers. Use DTO records.
- Inject `java.time.Clock`; never call `LocalDate.now()` directly in logic.
- Business rules are small classes returning `Optional<Violation(ruleCode, message)>`.
- Authorization is enforced on the server (SecurityConfig, @PreAuthorize, service
  checks). Hiding UI elements is not security.

## Business rules that are easy to get wrong
- Only working days count (Mon-Fri, minus holidays entered by HR).
- Paid leave balance is deducted at APPROVAL, restored on cancellation. Other types never deduct.
- Notice: 7 days for PAID. Sick/birth/bereavement can be declared after the fact.
- Sick/birth/bereavement require "justification provided" + a reference, else rejected at entry.
- The justification reference is visible ONLY to the team manager, HR and the requester. Colleagues see "Absent"
  (`typeCode = "ABSENT"`, no reference). Enforced in ONE mapper class (`LeaveRequestMapper`, `TeamAbsenceMapper`), not only the UI.
  The reference never appears in mails, notifications, logs or audit details.
- Minimum team staffing is an ALERT the manager confirms, not a hard refusal. It is computed at decision time from APPROVED
  absences only (pending requests do not count); the team size includes the manager. Approving with alerts needs `coverageConfirmed: true`.
- Overlap is checked against the user's own PENDING and APPROVED requests only.
- A manager cannot approve their own request; HR does. HR does not submit requests.
- The balance is rechecked at approval. The days really deducted are stored in `leave_requests.balance_deducted_days`; cancel restores exactly that amount and deletes the `absence_days` rows.
- Max 15 consecutive working days for PAID, rejected at entry.
- Priority score = 5 * rotation + min(seniority, 10); value = sum(score * working days).
  rotation = 1 if the employee had no approved leave in the same month last year, else 0.
- Rejected-at-entry requests are persisted (status REJECTED, `rejection_rule`, one `conflict_log` row per violation) and the API answers 422.

## Database rules
- Schema changes ONLY via new Flyway files in src/main/resources/db/migration.
  Never edit a migration that was merged. Hibernate ddl-auto stays `validate`.
- Migration file names use a timestamp, NOT a sequence number:
  `V<YYYYMMDDHHmm>__short_description.sql` (digits only, e.g. `V202611051430__add_leave_requests.sql`).
  Do not suggest `V2__...`/`V3__...`.
  `spring.flyway.out-of-order=true` is set. If a migration depends on an unmerged teammate migration, use a later timestamp.
- The baseline schema (all tables of the PDF) is the single file `V202611051500__initial_schema.sql`. Check it before proposing a new table or column; most needs are already covered.
- A migration change always comes with the matching JPA entity change in the same PR.
- Dev test data goes in `DevDataSeeder` (Java), never in migrations; only reference data belongs in SQL.
- All queries use bound parameters. Never concatenate SQL.
- Passwords are BCrypt hashes. No plaintext, no real passwords in seed files or logs.

## Frontend rules
- TypeScript `strict`. No `any` (use `unknown` and narrow). Run `pnpm run typecheck`.
- Never use `innerHTML` with API or user data. Build DOM with `el()` from `src/dom.ts`
  (or `createElement` + `textContent`). Never put API/user data in `href`/`src`; events use `addEventListener`.
- Reuse the shared helpers listed in `docs/frontend-components.md` (`el`, `confirmDialog`, ...)
  instead of writing new ones. A new shared component gets a section in that file in the same PR.
- Every Java DTO has a matching interface in `frontend/src/api/types.ts`; update both in the same PR.
- Dates stay ISO strings ("2027-08-09") end to end; avoid `new Date("YYYY-MM-DD")` for logic.
- All HTTP goes through `src/api/client.ts` (CSRF header, 401 handling, typed errors). Turn errors into French text with `ruleMessage()`; do not parse `ApiException.body` in pages.
- Reuse the existing `LeaveStatus` and `LeaveType` unions in `types.ts`; type policy objects are `LeaveTypeDto`. French labels of type codes live in one map, `leaveTypeLabel()`.
- `types.ts` is append-only: add your interfaces in your own block, do not reformat or reorder others. API modules belong to the page owner; do not edit a teammate's file.
- While an endpoint is not merged, develop against the mock switch (`VITE_MOCK=true`) with fixtures that match `docs/api-sprint-2.md`.
- Never compute business rules in the browser (coverage, balance, notice): preview values are hints, the server decides.
- CSS: variables in tokens.css, no raw hex or pixel spacing elsewhere, BEM class names,
  one class per selector, no IDs for styling, no `!important`.
- Custom elements render into `this`, without Shadow DOM.
- FullCalendar all-day `end` is exclusive: add one day.

## API contract and errors (Sprint 2)
- `docs/api-sprint-2.md` is the source of truth for endpoints, DTO fields and error bodies. Change that file in a PR BEFORE changing code.
- One error body: `ApiError(rule, message)`. Extra fields only through `RuleViolationError` (422, adds `requestId`, `violations`) and `CoverageAlertError` (409, `rule = "MIN_COVERAGE"`, adds `days`).
- Status codes: 400 invalid input, 401 not logged in, 403 role not allowed or self-approval, 404 not found OR not yours to see
  (never leak existence), 409 state conflict or coverage alert, 422 refused at entry by a business rule.
- User-visible messages are in French and contain the numbers (`Solde insuffisant : 5 jours disponibles, 9 demandés`).
- Rule codes are the `RuleCode` enum values; never invent strings in controllers.

## Transactions, concurrency, side effects
- NEVER throw from inside a transaction when the outcome must still be saved (a refused request is saved as REJECTED:
  return a result object and let the controller choose the 422). A RuntimeException rolls the transaction back.
- Decisions (approve, reject, cancel) load the request with `findByIdForUpdate` (pessimistic lock) and check the status first.
  Calling an action twice must not deduct or restore twice.
- Mails go through the `email_outbox` table and a scheduled worker; never send mail inside a request transaction.
  A mail failure must never break a request. Notification rows are written in the caller's transaction.
- Every state change writes an audit row (`AuditService`): CREATE, APPROVE, REJECT, CANCEL, DOWNLOAD.

## Justification documents (RustFS)
- The justification REFERENCE (text) stays mandatory as in the PDF. The file is an optional extra: no scenario may depend on it.
- Services use the `FileStorage` interface only. Tests use `InMemoryFileStorage`, never a real RustFS.
- The bucket is private. The browser never talks to RustFS: upload and download go through our API.
- Object key = `justifications/<requestId>/<random UUID>`. Never put the user's filename or personal data in a key.
- Validate on the server: max 5 MB, allowed types PDF/JPEG/PNG checked by file signature (magic bytes), not only the Content-Type header.
- Validate business rules BEFORE uploading. If the DB write fails after an upload, delete the object.
- Download: same permission as the reference (team manager and HR only), `Content-Disposition: attachment`, `X-Content-Type-Options: nosniff`, and write an audit log row with action DOWNLOAD.
- Never log file contents or the object key together with an employee name.

## ML service (optional)
- FastAPI, called from Java with timeouts and a fallback. Advisory only: it must
  never approve, reject or change a scenario outcome.

## How to work
- Small, focused changes (one rule or one slice per PR). Do not refactor unrelated code.
- Write or update a JUnit test with every rule change. Scenario tests use 2027 dates and a fixed Clock.
- Scenario tests (`Scenario2Test`, `Scenario3Test`, `Scenario4Test`) use the integration harness (real MySQL via Testcontainers, `TestData.seedSupportTeam()`, fixed Clock) and only the public service or HTTP API; assert on rule codes, not on message text.
- Every new endpoint adds its row to the role-matrix test (anonymous 401, employee, manager, HR) and a data-level test (another user's data gives 404).
- Domain tests cover boundaries: balance equal to days, ranges that touch, the day before and after a holiday.
- Prefer simple, readable code: beginners maintain this.
- Explain non-obvious choices in a short comment or in your answer.
- If requirements are unclear or conflict with this file, ask instead of guessing.
- Do not invent endpoints, columns or DTO fields: check the existing code first.
- Do not touch: merged migrations, CI config, pom.xml/package.json dependencies (without asking).
- Stay in your task's files. Shared files (`nav.ts`, `vite.config.ts`, `SecurityConfig`, `types.ts`) get small additive changes only.
- Code comments in English; user-visible text in French.

## Teaching mode (this is a student team)
When asked to implement something, briefly explain what the code does and why,
name the concept (transaction, filter chain, CSRF...), and mention one common mistake.
For debugging, give the likely cause and how to verify it before giving the fix.

## Commands
- `docker compose up -d` (MySQL + Mailpit), `mvn spring-boot:run`, `cd frontend && pnpm dev`
- Tests: `mvn test`, `cd frontend && pnpm run typecheck`
