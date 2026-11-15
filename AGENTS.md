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
- Tests: JUnit 5, Spring Boot Test
- File storage: RustFS (S3-compatible) through the AWS SDK v2 S3 client, behind the `FileStorage` interface
- Planning in ClickUp, code in GitHub (branch/PR names include the task ID CU-xxxx)

## Do NOT add
Lombok, MapStruct, Thymeleaf, React/Vue/Angular, Tailwind, Bootstrap, Shadow DOM,
JWT, microservices. Ask before adding any library or dependency.

## Architecture rules
- Package layout: web (controllers + dto) -> service -> repository; domain is plain Java.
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
- The justification reference is visible ONLY to the team manager and HR. Colleagues see "Absent".
  Enforced in the DTO mapping, not only the UI.
- Minimum team staffing is an ALERT the manager confirms, not a hard refusal.
- A manager cannot approve their own request; HR does.
- Max 15 consecutive working days for PAID, rejected at entry.
- Priority score = 5 * rotation + min(seniority, 10); value = sum(score * working days).
  rotation = 1 if the employee had no approved leave in the same month last year, else 0.
- Rejected-at-entry requests are persisted with the violated rule name.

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
- All HTTP goes through `src/api/client.ts` (CSRF header, 401 handling, typed errors).
- CSS: variables in tokens.css, no raw hex or pixel spacing elsewhere, BEM class names,
  one class per selector, no IDs for styling, no `!important`.
- Custom elements render into `this`, without Shadow DOM.
- FullCalendar all-day `end` is exclusive: add one day.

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
- Prefer simple, readable code: beginners maintain this.
- Explain non-obvious choices in a short comment or in your answer.
- If requirements are unclear or conflict with this file, ask instead of guessing.
- Do not invent endpoints, columns or DTO fields: check the existing code first.
- Do not touch: merged migrations, CI config, pom.xml/package.json dependencies (without asking).

## Teaching mode (this is a student team)
When asked to implement something, briefly explain what the code does and why,
name the concept (transaction, filter chain, CSRF...), and mention one common mistake.
For debugging, give the likely cause and how to verify it before giving the fix.

## Commands
- `docker compose up -d` (MySQL + Mailpit), `mvn spring-boot:run`, `cd frontend && pnpm dev`
- Tests: `mvn test`, `cd frontend && pnpm run typecheck`
