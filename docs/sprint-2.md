# Sprint 2 plan (weeks 3-4): requests, conflicts, business rules (Scenarios 2, 3, 4)

**Sprint goal:** an employee can ask for leave, the system refuses or alerts with exact reasons, the manager (or HR) decides, balances and the calendar data stay correct, mails and notifications go out, and Scenarios 2, 3 and 4 pass both as automated tests and by hand in the browser.

**Suggested dates:** Mon 30 Nov to Fri 11 Dec 2026 (10 working days). Sprint 1 was planned for 5 days and took about 3 weeks of calendar time, so this sprint is planned for two weeks on purpose. If your real deadline is shorter, drop the stretch tasks first, then S2-23 and S2-26 (see the cut list at the end).
**Scenarios covered:** 2, 3, 4. Scenarios 5, 6, 7 (optimizer, calendar and statistics, re-optimization) are Sprint 3; S2-28 prepares the optimizer on paper.

---

## 1. Analysis of Sprint 1

I read the repository you sent (code, git history, test reports, CI file, migration, docs). I could not rebuild or rerun the tests in my environment (no network, no Maven cache), so the numbers below come from your own Surefire reports and build output.

### What was delivered (good)
- **Scope:** S1-05 to S1-18 are merged through 16 pull requests into `dev`: users, teams and holidays APIs, role protection, working-day calculator, the first two rules, bootstrap and seed, the frontend shell, shared components, and the three HR pages.
- **Quality:** 106 tests pass in the reports (42 in `SecurityRulesTest` alone: role matrix, CSRF). The initial migration has not been edited since the first commit, so the Flyway rule was respected. `.env` is not committed.
- **Architecture rules were followed:** the `domain/` package has no Spring or JPA import, `Clock` is injected, rules are small classes returning `Optional<Violation>`, DTO records are used, a JSON 403 for `/api` and a forward to the access-denied page for pages.
- **You improved the project, not only filled it in:** `el()` DOM helper and `docs/frontend-components.md`, `BootstrapAdmin` separated from the dev seed, `.env` import, README and CONTRIBUTING updates, a page-location convention.
- **Process:** all 6 people committed code and 4 different people merged PRs. 47 commits in total.

### Gaps found (fixed in Sprint 2)
| # | Finding | Where it is handled |
|---|---|---|
| 1 | S1-19 (final verification) is not visible: no box of Scenario 1 is ticked in `docs/scenarios.md` | S2-01 |
| 2 | The two approved August 2026 leaves (Karim, Paul) are still a TODO in `DevDataSeeder`; they need the request entities | S2-13 |
| 3 | `CoverageCalculator` works with names and returns only dates. Scenario 3 needs present/required per day and user ids | S2-06 |
| 4 | `Violation` has no `alert(...)` factory yet, `RequestContext` lacks balance, overlap and justification data | S2-05 |
| 5 | Users: no active/inactive toggle although the column `users.active` exists; no rule 'one manager per team'; the last HR can be deleted or demoted | S2-04 |
| 6 | Local edit of `application.yml` (profile `bootstrap`) is uncommitted: easy to commit by mistake | S2-01 |
| 7 | `main` is behind `dev`; there is no release PR or tag | S2-01 |
| 8 | IDE files are tracked in git; a stray duplicate `Holiday` interface in `types.ts`; two controllers outside `web/controller/` | S2-01 |
| 9 | The home page is still the 'Boilerplate OK' placeholder; the nav has HR items only | S2-18 |
| 10 | No integration test touches a real database (all 106 tests are unit or `@WebMvcTest` with mocks). Scenarios 2-4 involve transactions, locking and SQL queries that mocks cannot prove | S2-03 |
| 11 | Cancel must restore the exact amount deducted; nothing stores it yet | S2-07 (new migration), S2-11 |

### Process observations
- **Review bottleneck:** one person made 10 of the 16 merges. Rotate the merger and reviewer (see S2-25).
- **Bursts:** 27 of 47 commits landed on 15-16 Nov. Mid-sprint check-ins (Wednesday of each week, 10 minutes) would show slippage earlier.
- **Author names:** the same person appears under two spellings in two cases. Set `git config user.name` consistently, or add a `.mailmap`.
- **Language:** code comments and rule messages mix French and English. Keep user-visible text in French (the PDF is in French); write new code comments in English and keep one language per file.
- **Logging:** `show-sql: true` is useful while learning but will flood CI logs; consider turning it off in the `test` profile (done in S2-03).

---

## 2. Decisions this plan makes (confirm or change them in S2-02)

| ID | Decision | Why |
|---|---|---|
| D1 | A request refused at entry is **saved** with status REJECTED and `rejection_rule`, one `conflict_log` row per violation, and the API answers **HTTP 422** with the `requestId`. | The PDF counts conflicts; the refusal is part of the history; the user sees it in 'Mes demandes'. |
| D2 | Overlap is checked against the user's **PENDING and APPROVED** requests only. | Rejected or cancelled requests free the dates. |
| D3 | **Coverage is checked at decision time**, not at submission. The manager inbox shows the alert in advance and approving needs `coverageConfirmed: true`. | The PDF says the manager is alerted and confirms; the situation can change between submission and decision. |
| D4 | Only **APPROVED** absences reduce coverage. The team size includes the manager. Pending requests do not count. | Matches Scenario 3 numbers (3 present of 4 required on 28, 29, 30 Jul). |
| D5 | **HR does not request leave** (403). A manager's request is approved by HR. Nobody approves their own request. | Avoids a deadlock when there is one HR user. |
| D6 | The justification reference is returned to the team manager, HR and **the requester themselves**. Never to colleagues. | The PDF restricts it from colleagues; hiding it from its owner would be odd. Change it if your teacher reads the rule more strictly. |
| D7 | Cancel: the requester, or HR on their behalf. Allowed for PENDING, or APPROVED not yet started. | Keeps history coherent. |
| D8 | Paid balance is deducted **at approval**, rechecked at approval, and the deducted amount is stored in `balance_deducted_days` so cancel restores exactly that. Pending requests do not reserve balance. | The PDF says deduct at approval; two pending requests could otherwise overspend. |
| D9 | Add **Testcontainers (MySQL)** as a test-scope dependency. | Only a real MySQL proves the Flyway migration, the locking and the queries. Needs Docker on every laptop (already required by the README). |
| D10 | In-app notifications use **polling (30 s)** now, SSE in Sprint 3. Mails go through the outbox and never contain a justification reference. | Simple first, same data model later. |

---

## 3. Who blocks whom (kept to a minimum)

**Rule of the sprint:** a task may hard-wait only on (a) your own earlier tasks, (b) the contract `docs/api-sprint-2.md` (S2-02), or (c) one of the handoffs below. Everything else is *not* a wait: you build against a mock or a fake and plug in the real code when it is merged. Each task in the CSV has its blocking dependencies in **Depends on** and what to fake in **Integrate with (does not block)**.

| Handoff | Deadline | From -> to | What must be merged | Fallback if it is late by half a day |
|---|---|---|---|---|
| H1 | Mon 30 Nov 12:00 | Algorithms -> Backend-1 | extended `RequestContext`, `DateRange`, `Violation.alert` (first step of S2-05) | Backend-1 mocks `RuleChecker` |
| H4 | Tue 1 Dec 9:00 | Frontend-1 -> Frontend-2 | all five page shells, nav items and `vite.config.ts` entries (S2-18) | Frontend-2 develops its module inside its own file and rebases |
| H2 | Tue 1 Dec 12:00 | Backend-1 -> Backend-2, Infra | entities, repositories, new migration, base DTO records (S2-07) | Backend-2 starts S2-04 / S2-14 prep |
| H3b | Tue 1 Dec 12:00 | Infra -> Backend-1 | `NotificationService` interface with an empty implementation (first step of S2-12) | Backend-1 mocks it |
| H5 | Tue 1 Dec 12:00 | Frontend-1 + Frontend-2 (pair) | `types.ts`, API modules, `ruleMessage`, mock fixtures (S2-19). Nobody waits: both do it together | n/a |
| H6 | Tue 1 Dec 18:00 | Infra -> all backend | test harness with MySQL, fixed Clock, `TestData` (S2-03) | write tests, run them when it lands |
| H3 | Wed 2 Dec 12:00 | Algorithms -> Backend-1, Backend-2 | `CoverageDay` record and `check(...)` signature (first step of S2-06) | stub that returns an empty list |

That is **7 small handoffs, all in the first two days**. After Wednesday noon nobody is blocked by a teammate except for the last verification tasks (S2-14 to S2-17, S2-24), which are scheduled after the merge they test.

**Frontend-1 and Frontend-2 do not block each other:** the shared files (`types.ts`, API modules, `nav.ts`, `vite.config.ts`, `ruleMessage`) are produced by the pair task S2-19 and by S2-18 in the first morning. After that, Frontend-1 owns `employee/new-request` + the bell + `api/requests.ts`, `api/leaveTypes.ts`, `api/notifications.ts`; Frontend-2 owns `employee/my-requests`, `manager/inbox`, `employee/team` + `api/inbox.ts` and the status badge component. Nobody edits the other's files.

**Backend ownership:** Backend-1 owns the request lifecycle (skeleton, submit, approve/reject). Backend-2 owns reads, visibility, cancel and users. Infra owns notifications, seed, test harness. Algorithms owns rules and coverage. Cancel (S2-11) was moved off the approve path: its tests create the APPROVED state with `TestData`.

**Shared file etiquette:** `types.ts` is append-only (each person adds their own interfaces in a separate block); the role-matrix test gets a row from whoever creates an endpoint; do not reformat files you do not own.

---

## 4. How to use this file in ClickUp

Same method as Sprint 1:
1. Create the list **Sprint 2**. Import `docs/sprint-2-tasks.csv` (Space or List, Import, Spreadsheet/CSV). Map `Task Name`, `Description`, `Checklist` (delimiter `|`), `Priority` (1 Urgent .. 4 Low), `Time Estimate`, `Tags` (delimiter `,`), `List`. `Area`, `Owner role`, `Depends on`, `Planned day` map to text fields or are ignored (they are also in the first line of each description).
2. Dependencies are not imported: set them by hand using the **Depends on** column.
3. Replace role labels by real people. Name branches and PRs with the ClickUp ID (`feat/CU-xxxx-submit-request`).
4. Tags: `mandatory`, `stretch`, `carry-over`, `critical-path`, `blocker`, `scenario-2/3/4`.
5. Add `docs/api-sprint-2.md` (provided with this plan, merged in S2-02) to the list description: it is the contract.

**Definition of done** (unchanged): merged by a reviewed PR with green CI, every checklist item ticked, works on a clean clone, the owner can explain every line. New for this sprint: a business rule is done only when it has a unit test with the numbers of the PDF.

---

## 5. Team load

Mandatory work (the pair task S2-19 counts 3 h for each of the two frontend people, on top of their own rows): **137 h**, stretch: **15 h**, over 10 working days.

| Role | Mandatory tasks | Hours |
|---|---|---|
| Infra | S2-01, S2-03, S2-12, S2-13, S2-17, S2-26 | 25 h |
| Everyone | S2-02, S2-24, S2-25 | 7 h |
| Backend-2 | S2-04, S2-09, S2-11, S2-14 | 22 h |
| Algorithms | S2-05, S2-06, S2-16 | 18 h |
| Backend-1 | S2-07, S2-08, S2-10, S2-15 | 28 h |
| Frontend-1 | S2-18, S2-20, S2-23 | 19 h |
| Frontend (pair) | S2-19 | 3 h |
| Frontend-2 | S2-21, S2-22 | 15 h |

The 'Everyone' row (S2-02, S2-24, S2-25) is 7 h **per person** on top of the personal totals. Stretch tasks go to Backend-2 (S2-27), Algorithms (S2-28), Frontend-2 (S2-29) when their own list is done.

## 6. Day-by-day plan

| Day | Focus |
|---|---|
| Mon 30 Nov | **S2-02 contract review (1 h, everyone; the contract is already written)**. Then: S2-05 step 1 (H1 by noon), S2-07 skeleton, S2-18 shells, S2-19 pair, S2-04, S2-01 hygiene |
| Tue 1 Dec | H4 (9:00), H2 + H3b + H5 (12:00), H6 test harness (18:00). Merge these first, everything else after. |
| Wed 2 Dec | H3 (12:00). S2-05 rules, S2-06, S2-08 start, S2-12, S2-20 start. 10-minute blockers check. |
| Thu 3 Dec | S2-06, S2-08, S2-09, S2-12, S2-20, S2-21 |
| Fri 4 Dec | S2-08 and S2-09 merged, S2-13 seed. **Week 1 review:** can you create a request in the UI against the real API? Switch frontends from mocks to the backend. |
| Mon 7 Dec | S2-10 approve/reject, S2-11 cancel, S2-20 finished, S2-22 inbox, S2-12 finished |
| Tue 8 Dec | S2-10 merged, S2-21, S2-23 bell. 10-minute blockers check. |
| Wed 9 Dec | S2-14 security tests, S2-15 and S2-16 scenario tests, S2-22 |
| Thu 10 Dec | S2-17, S2-24 walkthrough in the browser, bug fixing |
| Fri 11 Dec | Blockers fixed in the morning, S2-25 demo + retro, S2-26 plan Sprint 3. Nothing new starts after lunch. |

## 7. Dependency overview

```
Contract S2-02 ------------------------------> everybody (day 1, everyone attends)
H1  S2-05 step 1 -> S2-08            H2  S2-07 -> S2-09, S2-11, S2-12, S2-13
H3  S2-06 signature -> S2-09, S2-10  H3b S2-12 interface -> S2-08, S2-10
H4  S2-18 shells -> S2-21, S2-22, S2-29   H5 S2-19 pair (nobody waits)
H6  S2-03 harness -> all integration tests
Own chains:  Backend-1: S2-07 -> S2-08 -> S2-10 -> S2-15
             Algorithms: S2-05 -> S2-06 -> S2-16 (-> S2-28)
             Backend-2: S2-04 -> S2-09 -> S2-11 -> S2-14 (-> S2-27)
             Infra: S2-01, S2-03 -> S2-12 -> S2-13 -> S2-17
             Frontend-1: S2-18 -> S2-20 -> S2-23
             Frontend-2: S2-21 -> S2-22 (-> S2-29)
Verification (scheduled after the merges they test): S2-14..S2-17 -> S2-24 -> S2-25 -> S2-26
```
**Critical path:** S2-02 -> S2-07 -> S2-08 -> S2-10 -> S2-16 -> S2-24. Anything on it that slips by a day slips the sprint. The frontend works on mocks (S2-19) until Friday of week 1, so it is never blocked by the backend.

## 8. Risks and what to cut

| Risk | Plan |
|---|---|
| Testcontainers does not work on someone's laptop (Docker, Windows) | That person pairs on those tasks; CI is the reference. Fallback: scenario tests become service-level tests with an in-memory repository (slower to write, say so in S2-02). |
| Approve/reject (S2-10) grows | Split the concurrency test and the notification calls into a second PR; the core (status, balance, absence days) merges first. |
| Mail sending flaky | The outbox keeps the request working; test with a mocked `JavaMailSender`. |
| A handoff is late | Use the fallback column of section 3 and say so in the chat at once. The receiver never sits and waits. |
| Running late | **Cut order:** S2-29, S2-28, S2-27 (stretch), then S2-23 (bell: users can refresh), then the concurrency test in S2-10, then S2-26 moves to Sprint 3 day 1. Never cut S2-03, S2-05, S2-06, S2-08, S2-10, S2-14 or the three scenario tests. |

## 9. Things to confirm with your teacher or in S2-02

1. Is the notice period 7 calendar days for PAID only (as decided in Sprint 1)?
2. Should the justification reference be hidden from its own owner (D6)?
3. Can HR own a leave balance? (D5 assumes no.)
4. Is Testcontainers allowed (D9)? If not, which test strategy do they accept?

## Task blocks

### S2-01 - Close Sprint 1: hygiene fixes and release dev to main
**Area:** Infra | **Owner:** Infra | **Estimate:** 3 h | **Depends on:** nothing | **Planned:** Mon 30 Nov | **Tags:** mandatory,carry-over

**Goal.** Sprint 1 ends cleanly: `main` contains what works, the repo has no local leftovers, and Sprint 2 starts from a known state.

**Steps**
1. Revert the local edit of `src/main/resources/application.yml` (active profile `bootstrap` instead of `dev`). It must never be committed. If you need another profile, use the env var `SPRING_PROFILES_ACTIVE` or your `.env`.
2. Remove IDE files from Git (`git rm -r --cached .idea .vscode *.iml` if tracked) and make sure `.gitignore` lists them.
3. Delete the stray duplicate `Holiday` interface in `frontend/src/api/types.ts` (keep one) and run `pnpm run typecheck`.
4. Move `TeamController` and `UserController` into `web/controller/` (next to `AuthController`, `HolidayController`, `WorkingDayController`). Keep `GlobalExceptionHandler` in `web/`. Update imports and the `@WebMvcTest` list in `SecurityRulesTest`.
5. Tick the Scenario 1 boxes in `docs/scenarios.md` after a 10 minute manual check (the team did it in S1-19; re-do it quickly on a clean `dev`).
6. Open ONE PR `dev` -> `main` (title `release: sprint 1`). Merge it with a merge commit. Tag it: `git tag v0.1.0 && git push --tags`.
7. Set `git config user.name` / `user.email` the same way on every machine (the history shows two spellings for two people). Optional: add a `.mailmap` file.

**Done when**
- [ ] `application.yml` on `dev` still says `profiles.active: dev`
- [ ] No `.idea`/`.vscode` file is tracked
- [ ] `types.ts` has one `Holiday` interface and typecheck passes
- [ ] All controllers are in `web/controller/`, tests still green
- [ ] Scenario 1 boxes ticked in docs/scenarios.md
- [ ] `main` equals `dev` and is tagged v0.1.0

**Learn first.** what a merge commit is; why Git tracks files you later add to .gitignore (answer: it keeps tracking them until `git rm --cached`).

**Pitfalls.** committing your own profile change again (check `git diff` before every commit); renaming a package without updating `@WebMvcTest(...)` lists.

### S2-02 - API contract: review and accept docs/api-sprint-2.md
**Area:** Quality | **Owner:** Everyone | **Estimate:** 1 h | **Depends on:** nothing | **Planned:** Mon 30 Nov | **Tags:** mandatory,blocker

**Goal.** The API contract is already written (docs/api-sprint-2.md, with Java records and TypeScript interfaces for every endpoint, error format and the decisions D1 to D10). The team only reads it, fixes what it disagrees with, and merges it before anything else.

**Steps**
1. Infra opens one PR that adds `docs/api-sprint-2.md` (file provided with this plan) and merges it after a quick review.
2. Everyone reads sections 1 to 3 (20 min). Backend-1 and Frontend-1 read all of it and check it against what they plan to build.
3. Go through decisions D1 to D10 and the four questions in docs/sprint-2.md section 9 (15 min). If you disagree, edit the file in the same PR; otherwise write 'accepted' in the PR.
4. Answer the Testcontainers question (D9): yes or no. If no, tell Infra today, because S2-03 changes.
5. Agree the handoffs H1 to H6 and their deadlines (docs/sprint-2.md section 3). Anything not on that list must not wait for another person.

**Done when**
- [ ] docs/api-sprint-2.md merged
- [ ] Decisions D1 to D10 accepted or edited
- [ ] Testcontainers answered
- [ ] Handoffs H1 to H6 agreed

**Learn first.** REST status codes: 400 invalid input, 403 forbidden, 404 not found, 409 conflict with current state, 422 well-formed but refused by a business rule.

**Pitfalls.** changing a field name in code without changing the file first; two error shapes for the same case.

### S2-03 - Integration-test harness: Testcontainers, fixed Clock, test data
**Area:** Quality | **Owner:** Infra | **Estimate:** 5 h | **Depends on:** S2-02 | **Planned:** Tue 1 Dec | **Tags:** mandatory,blocker

**Goal.** Scenario tests can run against a REAL MySQL with the real Flyway migration, with a fixed date, in CI and on every laptop.

**Steps**
1. Add test-scope dependencies `org.testcontainers:mysql` and `org.testcontainers:junit-jupiter` (versions managed by the Spring Boot BOM or the Testcontainers BOM). CI runs on `ubuntu-latest`, which already has Docker.
2. Create `src/test/java/tn/school/absence/support/IntegrationTest.java`: a meta-annotation with `@SpringBootTest`, `@ActiveProfiles("test")`, `@Transactional` rollback per test where possible, and a shared static `MySQLContainer` (`mysql:8`) wired with `@ServiceConnection`.
3. Create `src/test/resources/application-test.yml`: `ddl-auto: validate`, Flyway enabled, `app.mail.worker.enabled: false`, storage mocked by the existing `InMemoryFileStorage`.
4. Create a `@TestConfiguration` that provides a fixed `Clock` bean marked `@Primary` (default `2027-06-01T09:00:00Z`, a Tuesday). Add a small helper `TestClock.setTo(LocalDate)` so a test can move the date.
5. Create `TestData` builders: `team()`, `employee(name, balance, hireYears)`, `manager()`, `hr()`, `holiday(date)`, `seedSupportTeam()` that inserts exactly the table of docs/scenarios.md (Omar, Nadia 18, Léa 10, Karim 20, Sonia 12, Paul 5, holidays 25 Jul and 13 Aug).
6. Write ONE smoke test: the context starts, Flyway applied the migration, `seedSupportTeam()` works, `leave_types` has 5 rows. Add the test to CI (`mvn -B verify` already runs it).
7. Document in README (section Tests) how to run integration tests and that Docker must be running.

**Done when**
- [ ] `mvn verify` runs the smoke test against MySQL
- [ ] CI is green with the new test
- [ ] The fixed Clock is injected in services during tests
- [ ] `seedSupportTeam()` matches the scenario table
- [ ] README explains how to run it

**Learn first.** what Testcontainers does (starts a throw-away Docker container for the test); why `@Transactional` on tests rolls back automatically.

**Pitfalls.** Docker not running locally (test fails with a connection error); a test that depends on another test's data; a time-dependent test using the real clock.

### S2-04 - Users: deactivate toggle, one manager per team, last-HR guard
**Area:** Backend | **Owner:** Backend-2 | **Estimate:** 5 h | **Depends on:** nothing | **Planned:** Mon 30 Nov - Tue 1 Dec | **Tags:** mandatory,carry-over

**Goal.** HR can deactivate a user instead of deleting them (history stays), and the user rules stop the data from becoming inconsistent. The `users.active` column already exists in the schema.
**Integrate with (does not block):** rebase on S2-01 when it is merged (controllers move package)

**Steps**
1. Add `active` to `AppUser` (column already in the migration, no new migration needed) and to `UserDto`, `UserUpdateRequest` (and the dedicated `PATCH /api/hr/users/{id}/active` with body `{ "active": false }` (contract #13)). Mirror it in `types.ts`.
2. `AppUserDetailsService`: build the `UserDetails` with `.disabled(!user.isActive())`. A deactivated user cannot log in (the login returns 401).
3. Rule 'one manager per team': creating or updating a user to MANAGER for a team that already has an active MANAGER returns 409 with a clear message.
4. Rule 'last HR': you cannot deactivate, delete, or change the role of the last active HR user (409).
5. Rule 'cannot delete someone who has requests' already exists as 409 for FK errors; make it explicit with a message once `leave_requests` rows exist.
6. Tests in `UserServiceTest` for the three rules and one security test: deactivated user login is refused.
7. Frontend (small, pair with Frontend-2 or do it yourself): add an Active toggle column to `pages/users.ts` using the shared helpers.

**Done when**
- [ ] Deactivated user cannot log in
- [ ] Second manager in a team gives 409
- [ ] Last HR cannot be deactivated, deleted or demoted
- [ ] Tests for all three rules
- [ ] UI toggle works and `types.ts` is updated

**Learn first.** Spring Security `UserDetails.isEnabled()`; soft delete vs hard delete.

**Pitfalls.** forgetting that HR users have `team_id = NULL` in the manager rule; checking the rule only in the create path and not in update.

### S2-05 - Domain rules: alert severity, balance, overlap, justification
**Area:** Algorithms | **Owner:** Algorithms | **Estimate:** 7 h | **Depends on:** S2-02 | **Planned:** Mon 30 Nov - Wed 2 Dec | **Tags:** mandatory,critical-path

**Goal.** The business rules of Scenarios 3 and 4 exist as small, pure, tested Java classes (no Spring, no JPA, no `LocalDate.now()`).
**Integrate with (does not block):** none. Step 2 (publish `RequestContext`/`DateRange`/`Violation.alert`) is handoff H1, Mon 30 Nov 12:00

**Steps**
1. FIRST (by Mon 12:00, handoff H1): a tiny PR with the extended `RequestContext`, `DateRange`, and `Violation.alert`. Backend-1 codes against it from Wednesday. The rules themselves follow in the same sprint week.
2. Add `Violation.alert(RuleCode, String message)` next to `blocking(...)`. `RuleChecker.hasBlocking` already ignores alerts; add a test that proves an alert alone does not block.
3. Extend `RequestContext` (a record in `domain/rule`). Keep the existing fields and add: `long requesterId`, `BigDecimal balance`, `boolean justificationProvided`, `String justificationRef`, `List<DateRange> activeRequests` (the user's PENDING and APPROVED ranges). Create a tiny `DateRange(start, end)` record with an `overlaps(DateRange)` method. Update `RuleTestData` so the old tests still compile.
4. `InsufficientBalanceRule`: applies only if `type.deductsBalance()`. Refuse if `workingDays > balance`. Message example: `Solde insuffisant : 5 jours disponibles, 9 demandés`.
5. `OverlapRule`: refuse if the requested range overlaps any range in `activeRequests` (inclusive on both ends: 9-13 Aug and 12-16 Aug overlap). Message names the overlapped dates.
6. `MissingJustificationRule`: applies only if `type.requiresJustification()`. Refuse if `justificationProvided` is false OR the reference is blank. Two different messages.
7. Check the existing rules against the PDF: `NoticePeriodRule` must NOT apply to SICK (notice_days = 0) and must count calendar days.
8. One test class per rule with the numbers of the scenarios (Paul 5 vs 9; Léa 9-13 vs 12-16; sick without proof). Boundary tests: balance == days is allowed; ranges that touch (13 Aug and 14 Aug) do not overlap.
9. Register the new rules in the list passed to `RuleChecker` (a `@Bean` in a config class, order: duration, notice, balance, overlap, justification). Order only affects the order of messages.

**Done when**
- [ ] `Violation.alert` exists and is tested
- [ ] Three new rules with their tests, boundaries included
- [ ] Existing rule tests still pass
- [ ] No Spring or JPA import in `domain/`
- [ ] Rule messages are in French and give the numbers

**Learn first.** the `Optional<Violation>` pattern already used in `NoticePeriodRule`; inclusive vs exclusive date ranges.

**Pitfalls.** off-by-one on range ends; using `LocalDate.now()` (always receive today from `RequestContext`); making the overlap rule look at CANCELLED/REJECTED requests (the service must filter them out before building the context).

### S2-06 - CoverageCalculator upgrade and MinCoverage alert rule
**Area:** Algorithms | **Owner:** Algorithms | **Estimate:** 6 h | **Depends on:** S2-05 | **Planned:** Wed 2 Dec - Thu 3 Dec | **Tags:** mandatory,critical-path

**Goal.** Given the approved absences of a team, the code answers: on which working days would approving this request leave fewer people than the minimum, and with what numbers (present / required).
**Integrate with (does not block):** Handoff H3 (Wed 2 Dec 12:00): merge the new `CoverageDay` record and the `check(...)` method signature (even with a simple body) so Backend-1 and Backend-2 can call it

**Steps**
1. FIRST (by Wed 12:00, handoff H3): merge the `CoverageDay` record and the `check(...)` signature, so S2-09 and S2-10 can compile against it.
2. Today `CoverageCalculator.daysBelowMinimum(...)` takes `Map<String, Set<LocalDate>>` keyed by name and returns only dates. Replace the API (keep old tests green by migrating them) with: `List<CoverageDay> check(int teamSize, int minStaff, Map<Long, Set<LocalDate>> approvedAbsencesByUserId, long requesterId, List<LocalDate> requestedWorkingDays)`.
3. `CoverageDay` is a record: `date`, `present`, `required`, `below` (boolean). `present` = team size minus the people already absent that day minus the requester (if not already absent). Return only the days that are below the minimum from a `belowMinimum(...)` helper, and the full list from `check(...)` for the manager screen.
4. The calculator receives the already-computed list of requested WORKING days (from `WorkingDayCalculator`). It must not look at weekends or holidays itself.
5. `MinCoverageRule implements Rule`: needs the coverage result in `RequestContext` (add `List<CoverageDay> coverage`, computed by the service). It returns `Violation.alert(MIN_COVERAGE, ...)` with a message like `28/07, 29/07, 30/07 : 3 présents sur 4 requis`.
6. Scenario 3 unit test (extend `Scenario3Test`): team of 5 (Nadia, Léa, Karim, Sonia, Paul), min 4, Karim approved 26-30 Jul; Sonia asks 28 Jul - 2 Aug (working days 28, 29, 30 Jul and 2 Aug). Expected: alert for 28, 29, 30 (3 of 4) and NO alert for 2 Aug (4 of 4).
7. More tests: nobody absent (no alert); requester already absent that day (not counted twice); min staff equal to team size; a one-day request.
8. Add a short javadoc with the Scenario 3 example. Pending requests do NOT reduce coverage (decision D4).

**Done when**
- [ ] `check(...)` returns present/required per day
- [ ] Scenario 3 numbers are tested: 28, 29, 30 Jul alert, 2 Aug no alert
- [ ] Old coverage tests migrated to the new API
- [ ] `MinCoverageRule` returns an ALERT, never BLOCKING
- [ ] Domain package still has no Spring import

**Learn first.** why we key absences by user id (names can repeat, ids cannot); the difference between a blocking rule and an alert.

**Pitfalls.** counting weekends as present people; forgetting that the manager is a team member and counts in `teamSize`; using PENDING requests as absences.

### S2-07 - Request skeleton: entities, repositories, migration, DTO records
**Area:** Backend | **Owner:** Backend-1 | **Estimate:** 5 h | **Depends on:** S2-02 | **Planned:** Mon 30 Nov - Tue 1 Dec | **Tags:** mandatory,critical-path

**Goal.** Everybody on the backend can start from the same entities, repositories and DTO records by Tuesday noon. Nothing else is in this task, so it can be merged fast.
**Integrate with (does not block):** S2-03 harness for repository tests

**Steps**
1. Create `entity/LeaveType` (read only, code is the id), `entity/LeaveRequest`, `entity/AbsenceDay` (composite key `(request_id, day)` with `@EmbeddedId`), and enum `RequestStatus {PENDING, APPROVED, REJECTED, CANCELLED}`. Column names must match the migration exactly (`ddl-auto: validate` will tell you).
2. New Flyway migration, named with a timestamp: `V<YYYYMMDDHHmm>__add_balance_deducted_days.sql`: `ALTER TABLE leave_requests ADD COLUMN balance_deducted_days DECIMAL(4,1) NOT NULL DEFAULT 0;`. It stores what approval really deducted, so a cancel restores exactly that. Never edit the initial migration.
3. Repositories: `LeaveRequestRepository` with `findByUserIdOrderBySubmittedAtDesc`, `findActiveByUserIdOverlapping(userId, start, end)` (PENDING or APPROVED, overlapping ranges), `findByTeamAndStatus(teamId, status)` (join users), `findByIdForUpdate` with `@Lock(PESSIMISTIC_WRITE)`. `AbsenceDayRepository` with `findByTeamAndDayBetween(teamId, from, to)` and `deleteByRequestId`. `LeaveTypeRepository`.
4. DTO records in `web/dto`, exactly as in docs/api-sprint-2.md: `LeaveRequestCreate`, `LeaveRequestDto` with a plain static `from(entity)` (full data, used when the requester sees their own request), `LeaveTypeDto`. Visibility mapping for OTHER viewers is Backend-2's S2-09, not here.
5. Repository tests (S2-03 harness; if the harness is not merged yet, write them and merge them with it): overlap query returns PENDING and APPROVED but not CANCELLED/REJECTED; touching ranges do not overlap.
6. Post in the team chat when merged: it is handoff H2.

**Done when**
- [ ] Entities map and the app starts with `ddl-auto: validate`
- [ ] New migration with a timestamp name, initial migration untouched
- [ ] Overlap query tested
- [ ] DTO records match the contract
- [ ] Merged by Tue 12:00

**Learn first.** JPA `@EmbeddedId`; `@Lock(PESSIMISTIC_WRITE)` (locks the row until the transaction ends).

**Pitfalls.** returning the entity from a controller (forbidden by AGENTS.md); column type mismatch with `validate`; growing this task: keep it small.

### S2-08 - Submit a request: service and POST /api/requests
**Area:** Backend | **Owner:** Backend-1 | **Estimate:** 9 h | **Depends on:** S2-02, S2-07 (own, H2), S2-05 step 1 (H1) | **Planned:** Wed 2 Dec - Fri 4 Dec | **Tags:** mandatory,critical-path

**Goal.** Scenario 2 and 3 entry rules work end to end: valid requests are saved as PENDING, refused ones are saved as REJECTED with the rule and logged as conflicts.
**Integrate with (does not block):** S2-05 rules and S2-12 notifications: use Mockito mocks of `RuleChecker` and `NotificationService` until they are merged

**Steps**
1. `LeaveRequestService.submit(userId, LeaveRequestCreate)` in one `@Transactional` method. Only EMPLOYEE and MANAGER may submit (HR gets 403: decision D5).
2. Validate shape first (400): end >= start, type exists, start and end are not both weekends. Compute `workingDays` with `WorkingDayService` (holidays from the DB). If 0 working days: 400 'no working day in this range'.
3. Build the `RequestContext` (type policy from `leave_types`, today from the injected `Clock`, balance from the user, the user's active ranges from the repository, justification flags) and call `RuleChecker.check`.
4. If any BLOCKING violation: save the request with status REJECTED, `rejection_rule` = first violated code, write one `conflict_log` row per violation, write an audit log row (CREATE with details). Return a RESULT object to the controller. Do NOT throw an exception from inside the transaction (a runtime exception rolls the transaction back and the REJECTED row would disappear).
5. If no blocking violation: save as PENDING, audit CREATE, and call `NotificationService.requestReceived(request)` (interface only for now; S2-12 implements it). Do not compute coverage here: the manager is alerted at decision time (D3).
6. `POST /api/requests`: 201 with the DTO on success; 422 with `RuleViolationError` (`rule`, `message`, `requestId`, `violations`) when rejected (the controller maps the result). Use `@Valid` for the body.
7. Persist `justification_provided` and `justification_ref` exactly as sent. The reference is never logged.
8. Unit tests with Mockito for each branch + integration tests for Scenario 3 first half: Paul 9 days with balance 5 is saved REJECTED/INSUFFICIENT_BALANCE; Léa 12-16 Aug while 9-13 Aug is PENDING is REJECTED/OVERLAP; both have a conflict_log row.
9. Add `AuditService.record(actorId, action, entityType, entityId, targetUserId, details)` if it does not exist yet; it is also used by S2-10 and S2-11.

**Done when**
- [ ] Valid request saved PENDING and returned with 201
- [ ] Refused request saved REJECTED with `rejection_rule` and `conflict_log` row
- [ ] Controller answers 422 with the agreed JSON and `requestId`
- [ ] HR cannot submit (403)
- [ ] Audit row written for every submission
- [ ] Tests for each branch

**Learn first.** `@Transactional` rollback rules (RuntimeException rolls back; returning a value does not); why we store refused requests (the PDF wants conflicts counted, and the rejection is part of the history).

**Pitfalls.** throwing inside the transaction; trusting `workingDays` from the client (always recompute on the server); loading all requests of the user instead of the overlap query.

### S2-09 - Read endpoints and visibility mappers
**Area:** Backend | **Owner:** Backend-2 | **Estimate:** 9 h | **Depends on:** S2-02, S2-07 (H2) | **Planned:** Thu 3 Dec - Fri 4 Dec | **Tags:** mandatory

**Goal.** The frontend can display everything it needs, and each endpoint returns only what the caller is allowed to see.
**Integrate with (does not block):** S2-05/S2-06 for the coverage alerts in the inbox: call `CoverageCalculator` through the published signature (H3) and use a stub until it is merged

**Steps**
1. Visibility mappers first: `LeaveRequestMapper.toDto(request, viewer)`: `justificationRef` is filled only when the viewer is HR, MANAGER of the requester's team, or the requester themselves (D6); null for everybody else. `TeamAbsenceMapper`: colleagues get `typeCode = "ABSENT"` for confidential types (shown as 'Absent'), manager and HR get the real type (`leave_types.is_confidential`). One place each, with unit tests: colleague sees null, manager and HR see the reference.
2. `GET /api/leave-types` (any authenticated user): code, label, `requiresJustification`, `noticeDays`, `maxConsecutiveWorkingDays`, `deductsBalance`. The form uses it to show the right fields.
3. `GET /api/requests/mine?status=`: the caller's requests, newest first, with `rejectionRule` and `decisionComment`.
4. `GET /api/manager/requests?status=PENDING`: for a MANAGER, the requests of their own team (not their own requests). For HR, the requests submitted by managers (HR approves those) plus, optionally, all pending ones. Each item includes `coverageAlerts` computed live with `CoverageCalculator` (this is how the manager is 'alerted for 28, 29, 30 Jul').
5. `GET /api/team/absences?from=&to=`: approved absences of the caller's team using `absence_days`; masked by `TeamAbsenceMapper` (colleagues see 'Absent'). HR may pass `teamId`.
6. `GET /api/requests/{id}`: allowed for the requester, their team manager, HR; anyone else gets 404 (not 403, so existence is not leaked).
7. Security rules: add the new URL patterns to `SecurityConfig` (`/api/manager/**` is already protected). Keep default-deny for everything else.
8. Tests with the S2-03 harness: manager of team A sees nothing of team B; employee cannot call the inbox.
9. Extend `MeDto` with `paidLeaveBalance` (null for HR) and `UserDto` is handled in S2-04; fix every `new MeDto(...)` call and test. Frontend-1 uses the field from the mock until this is merged.

**Done when**
- [ ] Visibility mappers tested (colleague null, manager/HR see reference)
- [ ] All five endpoints documented in docs/api-sprint-2.md are implemented
- [ ] Inbox items contain coverage alerts with present/required
- [ ] Colleague view never contains the reason or the reference
- [ ] Cross-team access returns 404
- [ ] Tests present

**Learn first.** difference between 403 (you may not) and 404 (we won't tell you it exists).

**Pitfalls.** N+1 queries when mapping (use a fetch join or a single query for names); filtering by team only in the frontend.

### S2-10 - Approve / reject: balance, absence days, coverage confirmation
**Area:** Backend | **Owner:** Backend-1 | **Estimate:** 9 h | **Depends on:** S2-08 (own), S2-06 signature (H3) | **Planned:** Mon 7 Dec - Tue 8 Dec | **Tags:** mandatory,critical-path

**Goal.** Scenario 2 (balance 10 -> 6) and the second half of Scenario 3 (alert, then confirm) and Scenario 4 (no self-approval) work.
**Integrate with (does not block):** S2-12 notifications (mock until merged)

**Steps**
1. `POST /api/manager/requests/{id}/approve` body `{ "coverageConfirmed": false }` and `POST .../reject` body `{ "comment": "..." }` (comment required on reject, max 300 characters).
2. In ONE transaction: load the request with `findByIdForUpdate` (pessimistic lock). If status is not PENDING: 409 (someone else decided first).
3. Authorization in the service, not only in `SecurityConfig`: the caller is the MANAGER of the requester's team, or HR. Nobody approves their own request (RuleCode `SELF_APPROVAL`, 403 with a clear message). A manager's own request can only be approved by HR (Scenario 4: Nadia cannot, Omar can).
4. Re-run the balance rule at approval time (two PENDING requests may together exceed the balance, because deduction happens at approval). If it fails: 409 with rule INSUFFICIENT_BALANCE; the manager can reject.
5. Re-compute coverage with approved absences. If at least one day is below the minimum and `coverageConfirmed` is false: 409 `CoverageAlertError` (`rule: "MIN_COVERAGE"`, `days` with present/required). If true: set `coverage_override_by` to the caller. Never approve silently.
6. On approval: status APPROVED, `decided_by`, `decided_at`; insert one `absence_days` row per WORKING day (type code included); if the type deducts balance, subtract `workingDays` from `users.paid_leave_balance` and store the same number in `balance_deducted_days`; audit APPROVE; `NotificationService.decisionMade`.
7. On rejection: status REJECTED, comment saved, audit REJECT, notification. No balance change, no absence days.
8. Tests: Léa 9-13 Aug approved by Nadia -> 4 days, balance 6, 4 `absence_days` rows (13 Aug missing); Nadia approving Nadia -> 403; Omar approving Nadia -> OK; Sonia's request first call 409 alert, second call with `coverageConfirmed: true` approved.
9. Concurrency test (optional but instructive): two threads approve the same request; exactly one succeeds.

**Done when**
- [ ] Léa's request: 4 days, balance 10 -> 6
- [ ] Sick/birth/bereavement/unpaid approval changes no balance
- [ ] Self-approval refused; HR approves a manager's request
- [ ] Coverage alert returned with numbers, then approval after confirmation sets `coverage_override_by`
- [ ] Absence days created for working days only
- [ ] Audit rows and notifications triggered

**Learn first.** pessimistic locking; idempotency (calling approve twice must not deduct twice); why the balance is re-checked at approval.

**Pitfalls.** deducting at submission by mistake; building the `absence_days` rows from calendar days instead of working days; using the `Clock` default instead of the injected one.

### S2-11 - Cancel a request: exact balance and calendar restore
**Area:** Backend | **Owner:** Backend-2 | **Estimate:** 4 h | **Depends on:** S2-07 (H2), S2-03 | **Planned:** Mon 7 Dec | **Tags:** mandatory

**Goal.** Cancelling a PENDING request deducts nothing; cancelling an APPROVED paid request gives the days back exactly and removes the absence from the calendar.
**Integrate with (does not block):** S2-10 (approve): tests create the APPROVED state with `TestData`, not through the approve service

**Steps**
1. `POST /api/requests/{id}/cancel`: allowed for the requester only (and HR in decision D7: HR may cancel on behalf). Locked read of the request.
2. Allowed statuses: PENDING or APPROVED. REJECTED/CANCELLED -> 409. An APPROVED request whose start date has already passed is refused (409, rule explained in message).
3. If it was APPROVED: add `balance_deducted_days` back to the user's balance (set to 0 afterwards), delete its `absence_days` rows.
4. Status CANCELLED, audit CANCEL, `NotificationService.requestCancelled` to the team manager (the Scenario 7 mail).
5. Tests (APPROVED/PENDING states created with `TestData`, not through S2-10): Karim's 6-10 Aug request cancelled while PENDING -> balance 20 unchanged (Scenario 2); an APPROVED paid request with `balance_deducted_days = 4` cancelled -> balance +4 and no absence rows (Scenario 7 first half); double cancel -> 409; another employee cancelling -> 404.

**Done when**
- [ ] PENDING cancel: no balance change
- [ ] APPROVED cancel: balance restored with `balance_deducted_days`, calendar rows deleted
- [ ] Second cancel gives 409
- [ ] Notification to the manager triggered
- [ ] Tests present

**Learn first.** why we store the deducted amount instead of recomputing it.

**Pitfalls.** restoring `workingDays` instead of `balance_deducted_days` (differs for non-deducting types, or after holiday edits).

### S2-12 - Notifications and email outbox worker (Mailpit)
**Area:** Backend | **Owner:** Infra | **Estimate:** 7 h | **Depends on:** S2-02, S2-07 (H2) | **Planned:** Thu 3 Dec - Mon 7 Dec | **Tags:** mandatory

**Goal.** Nadia gets a mail when a request arrives, the employee gets one on decision, both also appear as in-app notifications. A failing mail server never breaks a request.
**Integrate with (does not block):** none. Publishes the `NotificationService` interface on Tue 1 Dec 12:00 (handoff H3b) for Backend-1

**Steps**
1. Tue 1 Dec 12:00 (30 min, handoff H3b): publish the `NotificationService` interface (`requestReceived`, `decisionMade`, `requestCancelled`) with an empty implementation so S2-08, S2-10 and S2-11 can call it.
2. Real implementation `NotificationServiceImpl`: in the caller's transaction, insert a `notifications` row (JSON payload: requestId, type, dates, status) AND an `email_outbox` row (status PENDING, French subject and body, no justification reference in any mail).
3. `EmailOutboxWorker`: `@Scheduled(fixedDelay = 5000)`, reads up to 20 PENDING rows, sends with `JavaMailSender` (dependency `spring-boot-starter-mail` is already in `pom.xml`), sets SENT + `sent_at`, or on error increments `attempts`, stores `last_error`, and sets FAILED after 5 attempts. Add `@EnableScheduling`.
4. Check `spring.mail.host=localhost` and `port=1025` in `application.yml` (Mailpit in docker-compose, web UI on http://localhost:8025). Add `app.mail.worker.enabled` (default true; false in tests).
5. Endpoints: `GET /api/notifications?unreadOnly=true` and `POST /api/notifications/{id}/read` (only your own, otherwise 404). Add to `types.ts`.
6. Tests: unit test of the worker with a mocked `JavaMailSender` (success, failure, give up after 5); integration test: submitting a request creates exactly one notification for the manager and one outbox row.
7. Manual proof: submit a request in the UI, open Mailpit, see the mail.

**Done when**
- [ ] Mail appears in Mailpit after a request and after a decision
- [ ] Stopping Mailpit does not make `POST /api/requests` fail; rows stay PENDING then become FAILED
- [ ] Notification endpoints work and only return the caller's rows
- [ ] No justification text in any mail or notification payload
- [ ] Tests present

**Learn first.** the outbox pattern (write the mail row in the same transaction, send later); `@Scheduled`.

**Pitfalls.** sending the mail inside the request transaction (slow, and a mail failure would roll back the request); forgetting `@EnableScheduling`; the scheduler running during tests.

### S2-13 - Dev seed: August 2026 approved leaves
**Area:** Backend | **Owner:** Infra | **Estimate:** 2 h | **Depends on:** S2-07 (H2) | **Planned:** Fri 4 Dec | **Tags:** mandatory,carry-over

**Goal.** The demo database contains Karim 10-14 Aug 2026 and Paul 17-21 Aug 2026 as real APPROVED paid leaves (they make rotation = 0 for August 2027).

**Steps**
1. In `DevDataSeeder` (still `@Profile("dev")`, `@Order(2)`), after the users: create two `LeaveRequest` rows APPROVED, type PAID, `working_days = 5`, `decided_by` = Nadia, and the matching 5 `absence_days` rows each.
2. Do NOT change the balances: the table in docs/scenarios.md gives the CURRENT balances (Karim 20, Paul 5), and `balance_deducted_days` can stay 0 for historical data.
3. Remove the TODO comment. Update `DevDataSeederTest` (2 requests, 10 absence days, balances unchanged).
4. Keep it in Java, never in a migration (rule in AGENTS.md).

**Done when**
- [ ] Fresh `dev` database has the 2 historic leaves
- [ ] `DevDataSeederTest` covers them
- [ ] TODO removed
- [ ] Balances unchanged

**Learn first.** why seed data stays out of migrations.

**Pitfalls.** giving dates in 2027 by mistake (they are 2026); forgetting the `absence_days` rows (the optimizer in Sprint 3 reads rotation from them).

### S2-14 - Security tests for the new endpoints
**Area:** Quality | **Owner:** Backend-2 | **Estimate:** 4 h | **Depends on:** S2-09, S2-10, S2-11 (scheduled after their merge) | **Planned:** Wed 9 Dec | **Tags:** mandatory

**Goal.** The role matrix of Sprint 2 is proven by tests, so nobody can accidentally open a hole later.
**Integrate with (does not block):** each endpoint owner adds their own row to the role-matrix test in their PR; this task only completes and cross-checks it

**Steps**
1. Rule for the whole sprint: whoever creates an endpoint adds its row to the role matrix test in the same PR. This task completes the missing rows and adds the cross-team tests.
2. Extend the style of `SecurityRulesTest` (`@WebMvcTest`, mocked services) with a table-driven test: for each new URL and method, expected status for anonymous (401), EMPLOYEE, MANAGER, HR.
3. CSRF: every POST without the token returns 403, with `csrf()` it passes the security layer.
4. Integration tests (S2-03 harness) for data-level security: employee A cannot read, cancel or approve employee B's request; manager of team A cannot approve a request of team B (404); a colleague's `TeamAbsenceDto` has `typeCode = "ABSENT"` for SICK and no `justificationRef` anywhere.
5. Add the new endpoints to the security table in `docs/` (or README) so the matrix is documented.

**Done when**
- [ ] Every new endpoint appears in the role matrix test
- [ ] CSRF test per POST
- [ ] Cross-team and cross-user access tests
- [ ] Docs table updated

**Learn first.** the difference between URL-level security (SecurityConfig) and data-level security (service checks).

**Pitfalls.** testing only the happy path of a role; mocking the service in a test that is supposed to prove data-level security.

### S2-15 - Scenario 2 test: create and validate
**Area:** Quality | **Owner:** Backend-1 | **Estimate:** 5 h | **Depends on:** S2-10, S2-11, S2-12 | **Planned:** Wed 9 Dec - Thu 10 Dec | **Tags:** mandatory,scenario-2

**Goal.** The graded Scenario 2 is one automated test that mirrors the PDF step by step.
**Integrate with (does not block):** scheduled after S2-10 is merged (Tue 8 Dec); write the test skeleton and `TestData` setup earlier

**Steps**
1. Class `Scenario2Test` with the S2-03 harness, fixed clock Tue 1 Jun 2027, `seedSupportTeam()`.
2. Step 1: Léa submits PAID Mon 9 - Fri 13 Aug 2027. Assert `workingDays == 4` (the 13th is a holiday) and status PENDING; Nadia has one notification and one outbox row addressed to her email.
3. Step 2: Karim submits PAID Fri 6 - Tue 10 Aug. Assert `workingDays == 3`. Karim cancels it. Assert CANCELLED and his balance is still 20.
4. Step 3: Nadia approves Léa's request. Assert APPROVED, balance 6, 4 `absence_days` rows, Léa has a decision notification and an outbox row.
5. Keep names and dates identical to the PDF so a teacher can read the test next to the subject. Comment each assert with the checkbox it proves in docs/scenarios.md.

**Done when**
- [ ] Test passes in CI
- [ ] Every checkbox of Scenario 2 in docs/scenarios.md maps to an assert
- [ ] Test uses only the public service/HTTP API (no direct DB edits except seeding)

**Learn first.** reading a test as an executable specification.

**Pitfalls.** asserting on message text (use the rule code); sharing state with other scenario tests.

### S2-16 - Scenario 3 test: conflicts and coverage alert
**Area:** Quality | **Owner:** Algorithms | **Estimate:** 5 h | **Depends on:** S2-10, S2-06 | **Planned:** Wed 9 Dec - Thu 10 Dec | **Tags:** mandatory,scenario-3

**Goal.** The graded Scenario 3 passes automatically.
**Integrate with (does not block):** scheduled after S2-10 is merged (Tue 8 Dec); write the test skeleton and `TestData` setup earlier

**Steps**
1. Class `Scenario3Test` (integration; the existing domain `Scenario3Test` is renamed `CoverageScenario3Test` to avoid a clash).
2. Paul asks PAID Mon 9 - Fri 20 Aug (9 working days): REJECTED with rule INSUFFICIENT_BALANCE and message containing 5 and 9; a `conflict_log` row exists.
3. Léa has PENDING 9-13 Aug, then asks Thu 12 - Mon 16 Aug: REJECTED with OVERLAP.
4. Karim asks PAID Mon 26 - Fri 30 Jul; Nadia approves (no alert: 4 present). Sonia asks Wed 28 Jul - Mon 2 Aug (4 working days, PENDING). The manager inbox item for Sonia has `coverageAlerts` for 28, 29, 30 Jul with present 3 / required 4 and NOT 2 Aug.
5. Nadia's first approve call returns 409 MIN_COVERAGE with those three days. The second call with `coverageConfirmed: true` returns 200: APPROVED, Sonia's balance 12 -> 8, `coverage_override_by` = Nadia.

**Done when**
- [ ] Test passes in CI
- [ ] Alert days and numbers asserted exactly
- [ ] Overlap and balance refusals asserted by rule code
- [ ] `conflict_log` rows counted

**Learn first.** setting up a precondition state (approved Karim) through the real API instead of SQL.

**Pitfalls.** forgetting that 31 Jul and 1 Aug are a weekend (Sonia has 4 working days, not 6).

### S2-17 - Scenario 4 test: business rules and confidentiality
**Area:** Quality | **Owner:** Infra | **Estimate:** 5 h | **Depends on:** S2-10, S2-09 | **Planned:** Thu 10 Dec | **Tags:** mandatory,scenario-4

**Goal.** The graded Scenario 4 passes automatically.
**Integrate with (does not block):** scheduled after S2-10 is merged (Tue 8 Dec); write the test skeleton and `TestData` setup earlier

**Steps**
1. Class `Scenario4Test`. Set the fixed clock to Tue 6 Jul 2027 in this class (so 'starting in 3 days' and 'already started' are both true).
2. Léa asks PAID starting Fri 9 Jul (3 days away): REJECTED NOTICE_PERIOD.
3. Paul asks SICK Mon 5 - Wed 7 Jul (already started) without justification: REJECTED MISSING_JUSTIFICATION. Again with `justificationProvided = true` and a reference: accepted; sick has no notice rule; Paul's balance is still 5 after approval.
4. Nadia asks PAID Mon 20 Sep; Nadia tries to approve it: 403 SELF_APPROVAL. Omar approves it: OK.
5. Karim BIRTH Mon 6 Sep and Léa BEREAVEMENT Tue 7 Sep: each refused without proof, accepted with proof, balances unchanged.
6. Confidentiality: the colleague view of Paul's sick days (`/api/team/absences` as Léa) shows 'Absent' with no type and no reference; the manager view shows type SICK and the reference; HR sees it as well; Paul sees his own.

**Done when**
- [ ] Test passes in CI
- [ ] All six checkboxes of Scenario 4 map to asserts
- [ ] Confidentiality asserted through the HTTP layer with three different users

**Learn first.** writing the same scenario step with different users via `user(...)` in MockMvc.

**Pitfalls.** clock still set to the Scenario 2/3 date; a Saturday or Sunday start date.

### S2-18 - Frontend shell: page shells, nav per role, home page
**Area:** Frontend | **Owner:** Frontend-1 | **Estimate:** 5 h | **Depends on:** nothing | **Planned:** Mon 30 Nov - Tue 1 Dec | **Tags:** mandatory

**Goal.** Every role sees its own menu and can reach the Sprint 2 pages; the placeholder 'Boilerplate OK' home becomes a useful dashboard start.

**Steps**
1. Create ALL page shells in the first 2 hours, including those owned by Frontend-2 (`employee/my-requests.html`, `manager/inbox.html`, `employee/team.html`), each loading an empty module `pages/<name>.ts`. Add all five to `vite.config.ts` and all nav items. Merge by Tue 9:00 so Frontend-2 never edits the shared files (`nav.ts`, `vite.config.ts`).
2. Page locations (continues the convention in CONTRIBUTING.md): employee pages in `frontend/employee/` (`new-request.html`, `my-requests.html`), manager pages in `frontend/manager/` (`inbox.html`). Create minimal pages that mount the shell and a title.
3. Declare every new HTML file in `rollupOptions.input` in `vite.config.ts`. Run `pnpm build` and check the three files appear in the output.
4. `layout/nav.ts`: today it only has HR items. Add items per role: EMPLOYEE (Nouvelle demande, Mes demandes), MANAGER (the same + Validation), HR (existing + Validation). Role comes from `session.ts`.
5. Server side: `SecurityConfig` must allow `/employee/**` for EMPLOYEE and MANAGER, `/manager/**` for MANAGER and HR (already there). Add the `/employee/**` rule in a small backend PR with a test.
6. Home page (`main.ts`): show 'Bonjour <name>', the paid leave balance (from `/api/auth/me`, field `paidLeaveBalance`, added by S2-09; mock until then), and links to the pages of the role. Count of pending requests for managers comes in S2-22.
7. Add the new pages to `docs/frontend-components.md` only if you create a shared component.

**Done when**
- [ ] Shells for all 5 pages merged by Tue 9:00
- [ ] Each role sees the right menu
- [ ] Direct URL of a page of another role gives the access-denied page
- [ ] `pnpm build` includes all new pages
- [ ] Home page shows name and balance, no placeholder text

**Learn first.** Vite multi-page build; why the menu is only a convenience and the server does the real check.

**Pitfalls.** forgetting the `vite.config.ts` entry (page works in dev, 404 in the build); hiding a link and thinking it is secured.

### S2-19 - Frontend contract (pair): types, error helper, API modules
**Area:** Frontend | **Owner:** Frontend (pair) | **Estimate:** 3 h | **Depends on:** S2-02 | **Planned:** Mon 30 Nov - Tue 1 Dec (merged Tue 12:00 = H5) | **Tags:** mandatory

**Goal.** Pages can call typed functions instead of raw `fetch`, and the error format of the contract is handled in one place.

**Steps**
1. Frontend-1 and Frontend-2 do this together on one screen (screen share), so neither waits for the other. One PR, merged by Tue 12:00.
2. In `src/api/types.ts` add every interface of docs/api-sprint-2.md section 2 exactly as written: `LeaveTypeDto`, `LeaveRequestCreate`, `LeaveRequestDto`, `InboxItemDto`, `CoverageDayDto`, `ViolationDto`, `ApproveRequest`, `RejectRequest`, `TeamAbsenceDto`, `NotificationDto`, `NotificationPayload`. Reuse the EXISTING `LeaveStatus` and `LeaveType` unions (do not create `RequestStatus` or a second `LeaveType`). Extend the existing `ApiError` with the optional fields `requestId`, `violations`, `days`; add `paidLeaveBalance` to `MeDto` and `active` to `UserDto`.
3. Create the API modules, split by owner so that nobody edits the other's file afterwards: `api/leaveTypes.ts`, `api/requests.ts` (createRequest, myRequests, cancelRequest, teamAbsences) and `api/notifications.ts` belong to Frontend-1's pages; `api/inbox.ts` (inbox, approve, reject) belongs to Frontend-2's page. All go through `client.ts`.
4. Write `ruleMessage(error: unknown): string` that reads `ApiException.body` (`rule`, `message`, `violations`) and returns French text. Describe it in docs/frontend-components.md.
5. Mock switch: when `import.meta.env.VITE_MOCK === 'true'` each function returns a fixture, so both frontends work without the backend. Remove the switch in S2-24 if unused.
6. `pnpm run typecheck` passes in strict mode with no `any`.

**Done when**
- [ ] Types match the contract exactly
- [ ] API modules split by owner
- [ ] `ruleMessage` documented
- [ ] Mock fixtures for every call
- [ ] Merged by Tue 12:00

**Learn first.** TypeScript union types and `unknown` narrowing.

**Pitfalls.** typing a response as the entity you imagine instead of the contract; defining a second error format.

### S2-20 - New request page with live working-day preview
**Area:** Frontend | **Owner:** Frontend-1 | **Estimate:** 9 h | **Depends on:** S2-18, S2-19 | **Planned:** Wed 2 Dec - Mon 7 Dec | **Tags:** mandatory,scenario-2,scenario-3,scenario-4

**Goal.** An employee can create a request and understands immediately why one is refused.
**Integrate with (does not block):** S2-08 (real endpoint): develop on the mock, switch to the backend on Fri 4 Dec

**Steps**
1. Page `employee/new-request.html` + `pages/newRequest.ts`. Fields: type (select filled from `GET /api/leave-types`), start date, end date, and a justification block (checkbox 'Justificatif fourni' + reference text) shown ONLY when the selected type `requiresJustification`.
2. Live preview: when both dates are valid, call `GET /api/working-days?start&end` (debounce 300 ms) and show 'N jours ouvrés'. For types that deduct balance also show 'Solde après : X'. This is information only; the server recomputes everything.
3. Front-end hints (never the real check): show the 15 day maximum and the 7 day notice from the selected type in a small help line.
4. Submit with `createRequest`. Success -> toast and redirect to `my-requests.html`. HTTP 422 -> show `ruleMessage` in the form error area and a note 'La demande refusée est enregistrée dans Mes demandes'. 400 -> show field errors with the shared form-error helper.
5. Disable the button while sending (no double submit). Keep all text in French; build the DOM with `el()`, no `innerHTML` with data.
6. Accessibility basics: labels linked to inputs, error text with `role="alert"`.
7. Manual tests (write them in the PR): Scenario 2 Léa 9-13 Aug shows 4; Scenario 3 Paul 9 days shows the refusal numbers; Scenario 4 sick without proof refused.

**Done when**
- [ ] Justification fields appear only for SICK, BIRTH, BEREAVEMENT
- [ ] Preview shows 4 for 9-13 Aug 2027
- [ ] Each of the 5 rule codes shows a readable French message
- [ ] No double submission
- [ ] No `innerHTML` with data

**Learn first.** debouncing; how the server error body reaches the page (`ApiException`).

**Pitfalls.** calling the working-day API on every keystroke; trusting the preview as validation; dates parsed with `new Date('YYYY-MM-DD')` (time-zone shift, forbidden by AGENTS.md).

### S2-21 - My requests page with cancel
**Area:** Frontend | **Owner:** Frontend-2 | **Estimate:** 7 h | **Depends on:** S2-18, S2-19 | **Planned:** Thu 3 Dec - Tue 8 Dec | **Tags:** mandatory,scenario-2

**Goal.** An employee sees all their requests with their status, understands each refusal, and can cancel.
**Integrate with (does not block):** S2-09, S2-11 (real endpoints): develop on the mock, switch when merged

**Steps**
1. Page `employee/my-requests.html` + `pages/myRequests.ts`: table with type, dates, working days, status badge (PENDING, APPROVED, REJECTED, CANCELLED; colors from CSS tokens, never colour alone: also the word), submitted date.
2. For REJECTED rows show the reason: the rule code translated to a French sentence (map in one place) or the manager's `decisionComment`.
3. Status filter (select) and an empty state ('Aucune demande').
4. Cancel button for PENDING and for future APPROVED requests. Use `confirmDialog()` ('Annuler cette demande ? Le solde sera restitué' only for approved paid leave). After success reload the list and show a toast; on 409 show the server message.
5. Show the user's current balance at the top (re-fetched after a cancel, to see 6 -> 10).
6. `justificationRef` is shown only to its owner here (decision D6).

**Done when**
- [ ] List, filter and empty state work
- [ ] Rejected rows show a readable reason
- [ ] Cancel updates the list and the balance
- [ ] Uses shared helpers (`el`, `confirmDialog`, toast)

**Learn first.** optimistic vs reloaded UI; why we reload after a mutation.

**Pitfalls.** building table cells with `innerHTML`; leaving the cancel button active during the request.

### S2-22 - Manager / HR inbox with coverage confirmation
**Area:** Frontend | **Owner:** Frontend-2 | **Estimate:** 8 h | **Depends on:** S2-18, S2-19 | **Planned:** Mon 7 Dec - Wed 9 Dec | **Tags:** mandatory,scenario-2,scenario-3,scenario-4

**Goal.** Nadia sees pending requests, is warned about coverage with real numbers, and decides in two clicks.
**Integrate with (does not block):** S2-10 (real approve/reject): develop on the mock including the 409 alert fixture

**Steps**
1. Own the status badge component (`components/statusBadge.ts`) and document it; Frontend-1 does not need it (the form has no status).
2. Page `manager/inbox.html` + `pages/inbox.ts`: list of PENDING requests of the team (HR sees manager requests). Row: employee, type, dates, working days, submitted date. A detail panel or dialog shows the justification reference when present (the server only sends it to the right roles).
3. If the item has `coverageAlerts`, show a visible warning banner on the row: 'Sous l'effectif minimum : 28/07 (3/4), 29/07 (3/4), 30/07 (3/4)'.
4. Approve button: call `approve(id, false)`. On 409 with `rule === "MIN_COVERAGE"` open a dialog listing the days and numbers with the buttons 'Annuler' and 'Confirmer malgré l'alerte'. Confirm calls `approve(id, true)`.
5. On 409 for a balance or a status change show the message and refresh the list.
6. Reject button opens a dialog with a required comment (max 300 characters, counter). Call `reject`.
7. The inbox shows a count badge in the nav if there are pending requests (reuse the inbox call).
8. If the server answers 403 SELF_APPROVAL, show 'Un manager ne peut pas valider sa propre demande' (the inbox normally hides the caller's own requests; this is the safety net).

**Done when**
- [ ] Warning shown BEFORE clicking approve when alerts exist
- [ ] Confirm dialog shows days with present/required
- [ ] Reject requires a comment
- [ ] 403 self approval shows a clear message
- [ ] List refreshes after each action

**Learn first.** designing a two-step confirmation (try, get a 409, confirm) for a risky action.

**Pitfalls.** approving twice because the button stays active; computing coverage in the browser (the server owns it).

### S2-23 - Notification bell (polling)
**Area:** Frontend | **Owner:** Frontend-1 | **Estimate:** 5 h | **Depends on:** S2-18, S2-19 | **Planned:** Tue 8 Dec - Wed 9 Dec | **Tags:** mandatory

**Goal.** Users see new notifications without reloading. Real-time push (SSE) is planned for Sprint 3; polling is the simple first version.
**Integrate with (does not block):** S2-12 (real notifications): develop on the mock

**Steps**
1. Add a bell with an unread count in `layout/nav-bar.ts`. Poll `GET /api/notifications?unreadOnly=true` every 30 s, only while the tab is visible (`document.visibilityState`) and stop on 401.
2. Click opens a small panel with the latest items (French sentence built from `type` and payload: 'Nouvelle demande de Léa du 09/08 au 13/08', 'Votre demande a été approuvée'). Clicking an item marks it read and goes to the right page.
3. 'Tout marquer comme lu' button. Empty state.
4. Isolate the polling in `notifications/poller.ts` with `start()` / `stop()` so Sprint 3 can swap it for SSE without touching the UI.
5. Describe the component in docs/frontend-components.md.

**Done when**
- [ ] Unread count updates within 30 s
- [ ] Items are marked read
- [ ] No polling in a hidden tab
- [ ] Component documented

**Learn first.** `setInterval` and cleanup; Page Visibility API.

**Pitfalls.** overlapping requests when one poll is slow; text built with `innerHTML` from the payload.

### S2-24 - Browser walkthrough of Scenarios 2, 3 and 4
**Area:** Quality | **Owner:** Everyone | **Estimate:** 4 h | **Depends on:** all Sprint 2 tasks except S2-25..S2-29 | **Planned:** Thu 10 Dec | **Tags:** mandatory

**Goal.** The graded scenarios work on a clean clone through the real UI, not only in tests.

**Steps**
1. Pair up: one person on a clean clone (`docker compose down -v`, fresh `dev` seed), one reading the PDF aloud.
2. Play Scenario 2, 3, 4 literally in the browser with the three roles. Use the fixed seed; if a date is now in the past for the notice rule, change the system date or use the test environment only for that step and say so.
3. Open Mailpit and check each mail of Scenario 2.
4. Note every bug as a ClickUp task `BUG-...`; fix the blockers on Friday morning.
5. Tick the boxes of Scenarios 2, 3, 4 in docs/scenarios.md only for what you actually saw working.
6. Remove the `VITE_MOCK` switch if unused; update README (new pages, how to test scenarios) and docs/clickup.md links.

**Done when**
- [ ] Scenario 2, 3, 4 boxes ticked with evidence (screenshots in the PR)
- [ ] Bugs listed and the blockers fixed
- [ ] README updated

**Learn first.** exploratory testing.

**Pitfalls.** testing only on your own machine state; ticking a box because the unit test passes.

### S2-25 - Sprint 2 demo and retrospective
**Area:** Quality | **Owner:** Everyone | **Estimate:** 2 h | **Depends on:** S2-24 | **Planned:** Fri 11 Dec | **Tags:** mandatory

**Goal.** Show the three scenarios, then improve how the team works.

**Steps**
1. Demo (20 min): the owner of each scenario runs it live in the browser in the order of the PDF. Someone watches the clock.
2. Retrospective (30 min): what slowed us down? Look at the Sprint 1 numbers: one person merged 10 of 16 PRs and half of all commits landed on two days. Agree on one change (for example: two reviewers rotate, PRs under 400 changed lines, merge small PRs daily).
3. Write the agreed actions in `docs/retro-2.md` (5 lines).

**Done when**
- [ ] Demo done
- [ ] `docs/retro-2.md` merged with at least one concrete action

**Learn first.** blameless retrospectives.

**Pitfalls.** retro without an owner for each action.

### S2-26 - Plan Sprint 3 and choose optional features
**Area:** Quality | **Owner:** Infra | **Estimate:** 3 h | **Depends on:** S2-25 | **Planned:** Fri 11 Dec | **Tags:** mandatory

**Goal.** Sprint 3 has a plan the same day Sprint 2 ends.

**Steps**
1. Read Scenarios 5, 6, 7 and the optional features list in Sujet1.pdf again.
2. Candidate Sprint 3 scope: optimizer (score, greedy, FIFO comparison, `optimization_runs`) for Scenario 5; calendar + statistics + dashboards for Scenario 6; re-optimization on cancel for Scenario 7; SSE notifications; `.ics` export that omits confidential reasons; HR audit-log page with employee filter; justification file upload.
3. Choose 1 or 2 optional features with an estimate each; drop one if the Sprint 2 velocity was below plan.
4. Ask Claude to generate `docs/sprint-3.md` and `docs/sprint-3-tasks.csv` in the same format, sending the repo state and the retro notes.

**Done when**
- [ ] Sprint 3 scope agreed
- [ ] Optional features chosen

**Learn first.** velocity (hours done vs hours planned).

**Pitfalls.** adding scope when velocity is below plan.

### S2-27 - [Stretch] Justification file upload and download (RustFS)
**Area:** Backend | **Owner:** Backend-2 | **Estimate:** 8 h | **Depends on:** S2-10 | **Planned:** Thu 10 Dec - Fri 11 Dec | **Tags:** stretch

**Goal.** A medical document can be attached to a request and downloaded only by the team manager and HR, with every download logged.

**Steps**
1. `POST /api/requests/{id}/justification-file` (multipart, owner only, while PENDING, max 5 MB: the limit already exists). Accept PDF, PNG, JPEG after checking the content type AND the first bytes (magic numbers), never the file name extension.
2. Store through the existing `FileStorage` interface under a random key; save key, sanitized name, content type, size in the `justification_file_*` columns.
3. `GET /api/requests/{id}/justification-file`: manager of the team and HR only; stream with `Content-Disposition: attachment` and `X-Content-Type-Options: nosniff`; write an audit row with action DOWNLOAD.
4. Frontend: a file input in the new-request form and a download link in the inbox (link built from the id, never from data).
5. Tests with `InMemoryFileStorage`.

**Done when**
- [ ] Wrong type or oversized file refused
- [ ] Colleague gets 404 on download
- [ ] Download creates a DOWNLOAD audit row

**Learn first.** why never to trust the browser's content type.

**Pitfalls.** using the user's file name as the object key (path traversal).

### S2-28 - [Stretch] Optimizer design spike for Scenario 5
**Area:** Algorithms | **Owner:** Algorithms | **Estimate:** 4 h | **Depends on:** S2-06 | **Planned:** Fri 11 Dec | **Tags:** stretch

**Goal.** Sprint 3 starts with a design, not a blank page.

**Steps**
1. Write `docs/optimizer.md`: input (requests of one window), score = 5 x rotation + min(seniority, 10), value = sum(score x working days), constraint = coverage never below the minimum on any day.
2. Work the PDF example by hand: Sonia 8, Léa 7, Karim 6, Paul 1, 5 days each, only one can be granted (value 40) versus FIFO (Paul only, value 5).
3. Propose the algorithm (greedy by score, then compare with exhaustive search for 4-8 requests) and write 3 failing JUnit tests with the numbers above.
4. List what the optimizer needs from the database (rotation from `absence_days` of the previous year).

**Done when**
- [ ] `docs/optimizer.md` merged
- [ ] 3 tests written (disabled until Sprint 3)

**Learn first.** knapsack-style selection under constraints.

**Pitfalls.** optimizing before the data model for rotation is clear.

### S2-29 - [Stretch] Simple masked team absence list
**Area:** Frontend | **Owner:** Frontend-2 | **Estimate:** 3 h | **Depends on:** S2-18, S2-19 | **Planned:** Fri 11 Dec | **Tags:** stretch

**Goal.** A first read-only view of who is absent next weeks, before the FullCalendar of Sprint 3.
**Integrate with (does not block):** S2-09 (real endpoint)

**Steps**
1. Page `employee/team.html`: date range (default current month), table day / employee / type-or-'Absent' / status from `GET /api/team/absences`.
2. Highlight holidays (from `GET /api/holidays`) and weekends are skipped.
3. Colleagues see 'Absent' for confidential types; manager and HR see the type.

**Done when**
- [ ] Masking verified with a SICK absence
- [ ] Holidays highlighted

**Learn first.** grouping rows by date in TypeScript.

**Pitfalls.** doing the masking in the browser (it is the server's job).
