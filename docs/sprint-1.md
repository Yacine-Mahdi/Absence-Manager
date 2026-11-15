# Sprint 1 plan (week 1): foundation + Scenario 1

**Sprint goal:** everyone runs the project from a clean clone, HR can manage teams, users and holidays through the UI with real role protection, and the Scenario 1 checklist is green.

**Suggested dates** (if you start Monday 9 Nov 2026): Mon 9 to Fri 13 Nov.
**Scenario covered:** 1 (entities and roles). Scenarios 2 to 4 are prepared (rules, calculator) but belong to Sprint 2.

## How to use this file in ClickUp

1. Create the list **Sprint 1** and the custom fields: *Area* (Infra, Backend, Algorithms, Frontend, Quality), *Scenario* (1-7), *Estimate* (use ClickUp's time estimate). Tags: `mandatory`, `stretch`, `blocked`.
2. **Fast way:** import `docs/sprint-1-tasks.csv` (Space or List, Import, Spreadsheet/CSV). Each row becomes a task that already contains its **plain-text description** (goal, steps, learning points, pitfalls) and its **checklist** ("Done when" items). In the mapping screen:
   - `Task Name` to Task name, `Description` to Description content, `Checklist` to Checklist, `Priority` to Priority, `Time Estimate` to Time estimate, `Tags` to Tags, `List` to List.
   - Delimiters: **`|`** for `Checklist`, **`,`** for `Tags`.
   - Priority uses ClickUp's numbers: 1 Urgent, 2 High, 3 Normal, 4 Low.
   - `Area` can map to your *Area* custom field. `Owner role`, `Depends on` and `Planned day` can map to text fields, or be ignored (they are also written in the first line of each description).
   - Not imported by ClickUp's CSV import, so do them by hand afterwards: **dependencies** (use the "Depends on" column as your guide), assignees (replace the role labels with real people), and rich formatting (descriptions are plain text; the formatted version stays in this file).
   - If accented letters look broken, re-save the CSV as UTF-8. If the time estimates are rejected, check the accepted time format in the mapping step.
3. **Manual way (or to get formatted text):** create one task per `### S1-xx` block. Paste "Goal" at the top of the description, the "Steps" as subtasks or a checklist, and "Acceptance criteria" as a second checklist named *Done when*. If pasted `- [ ]` lines do not turn into checkboxes, type `[]` in the editor to create them, or use ClickUp's Checklist feature.
4. Set **Depends on** with ClickUp dependencies, so the Timeline view shows the critical path.
5. Name branches and PRs with the task's ClickUp ID (`feat/CU-xxxx-users-api`), as in CONTRIBUTING.md.

## Definition of ready and done

A task is **ready** when it has an owner, an estimate and a clear goal.
A task is **done** when: merged by a reviewed PR with green CI, every acceptance criterion ticked, works on a clean clone, and the owner can explain every line to the team.

## Team roles and load

| Role | Tasks | About |
|---|---|---|
| Infra (1) | S1-01, S1-02, S1-03, S1-09, S1-19 lead | 22 h |
| Backend-1 | S1-04 presenter, S1-05, S1-08 | 17 h |
| Backend-2 | S1-06, S1-07 | 11 h + reviews |
| Algorithms (1) | S1-10, S1-11, S1-12 stretch | 15 h |
| Frontend-1 | S1-13, S1-16, S1-18 | 17 h |
| Frontend-2 | S1-14, S1-15, S1-17 | 18 h |
| Everyone | S1-02, S1-04, S1-19, S1-20, S1-21 | 8 h each |

Hours are estimates for beginners, including learning time. Backend-2 has slack on purpose: they review and unblock the others.

## Day-by-day plan

| Day | Focus |
|---|---|
| Mon | S1-01 to S1-04: repo, clean-clone run by everyone, schema review, Team feature walkthrough. Nobody codes features before the clean-clone run works for them. |
| Tue | Start S1-05, S1-06, S1-10, S1-13, S1-14. Merge small PRs early. |
| Wed | S1-07, S1-09, S1-15, S1-16. Mid-week 10 min blockers check. |
| Thu | S1-08, S1-17, S1-18, S1-11. Integration: pages talk to the real APIs. |
| Fri | S1-19 verification, S1-20 demo and retro, S1-21 plan Sprint 2. Nothing new starts on Friday afternoon. |

## Dependency overview

```
S1-01 -> S1-02 -> everything else
S1-03 (schema review) -> merge of the initial migration
S1-05 Users API -> S1-17 Users page
S1-06 Holidays API -> S1-18 Holidays page, S1-10 WorkingDayService
S1-07 role protection -> S1-14 page guard, S1-19
S1-13 shell + S1-15 components -> S1-16, S1-17, S1-18
S1-09 bootstrap/seed -> S1-19
```

---

## Infra and onboarding

### S1-01 · Publish the repo, protect `main`, get CI green
**Area:** Infra · **Owner:** Infra · **Estimate:** 4 h · **Priority:** Urgent · **Tags:** mandatory

**Goal**
The team repository exists, builds in CI, and nobody can push straight to `main`.

**Steps**
1. Unzip the boilerplate into a new GitHub repository (private if the school allows). Commit `.gitignore`, `.gitattributes`, `.editorconfig` first.
2. In `frontend/`, run `pnpm install` and **commit `pnpm-lock.yaml`** (CI uses `--frozen-lockfile`).
3. Optional: `mvn wrapper:wrapper` and commit the generated `mvnw` files.
4. Push. Open the *Actions* tab and fix CI until both jobs (`backend`, `frontend`) are green. If pnpm cannot be installed in CI, upgrade `pnpm/action-setup` to its latest major version.
5. GitHub: Settings, Branches, add a rule for `main`: require a pull request, 1 approval, and the status checks `backend` and `frontend`.
6. Invite the 5 teammates. Connect the GitHub integration in ClickUp (Settings, Integrations).
7. Fill in the ownership table in `README.md`.

**Done when**
- [ ] CI is green on `main`
- [ ] Direct push to `main` is refused
- [ ] A test PR with a ClickUp ID in the title shows on the ClickUp task
- [ ] `pnpm-lock.yaml` is committed

**Learn first:** what a status check is; how a protected branch works.
**Pitfalls:** forgetting the lockfile (CI fails); committing `.env`; Windows line-ending warnings (`.gitattributes` fixes them).

---

### S1-02 · Everyone runs the project from a clean clone
**Area:** Infra · **Owner:** each person (Infra leads) · **Estimate:** 2 h each · **Priority:** Urgent · **Depends on:** S1-01 · **Tags:** mandatory

**Goal**
All 6 machines run the same stack, and the README is proven correct.

**Steps**
1. Install the tools from README section 2 (JDK 25, Node 24, pnpm 12, Docker, Maven) and check each version.
2. Clone the repo and follow README section 4 **exactly**, without asking for help first.
3. Log in as Omar, Nadia and Léa. Check the 403 on `/api/hr/teams` as Léa, and the BCrypt hashes in MySQL (README step 5).
4. Every place you hesitated or got an error: add it to the README troubleshooting table in a small PR.
5. Run `mvn test` and `pnpm typecheck`.

**Done when**
- [ ] The app runs and you can log in with all three roles
- [ ] `mvn test` and `pnpm typecheck` pass locally
- [ ] You added at least one README improvement (or wrote "nothing unclear" in the task)

**Learn first:** read `README.md` sections 1 and 8 (what runs where, project layout).
**Pitfalls:** wrong JDK in Maven (`mvn -version`), port 3306 already used, starting the frontend before the backend.

---

### S1-03 · Review the database schema together and publish the diagram
**Area:** Infra · **Owner:** Infra (all review) · **Estimate:** 3 h · **Priority:** High · **Tags:** mandatory

**Goal**
Agree on the schema **before** the first migration is merged and used by everyone. After the merge the file is frozen.

**Steps**
1. Paste the DBML into dbdiagram.io. Export a PNG to `docs/schema.png` and keep the `.dbml` as `docs/schema.dbml`.
2. 45-minute team session: walk through `V202611051500__initial_schema.sql` table by table. For each table, one person explains why it exists and which scenario uses it.
3. Check each business rule has a home: balance deduction, notice period, justification, coverage override, optimizer comparison, audit, outbox.
4. Fix anything wrong **in the file itself** (allowed until first merge). Note decisions in a ClickUp Doc.
5. Run `docker compose down -v`, `up -d`, start the backend, confirm Flyway applies it and the seeder runs.
6. Merge. From now on: new migration files only.

**Done when**
- [ ] Every member can explain `leave_requests`, `absence_days` and `optimization_runs`
- [ ] Diagram and DBML are in `docs/`
- [ ] Clean-database start works
- [ ] The decision log lists any change made during the review

**Learn first:** what a foreign key and an index are; why `absence_days` has one row per day.
**Pitfalls:** editing the migration after teammates already ran it; forgetting `docker compose down -v` before the clean test.

---

### S1-04 · Walkthrough session: follow one request through the Team feature
**Area:** Quality · **Owner:** Backend-1 presents, all attend · **Estimate:** 1.5 h each · **Priority:** High · **Tags:** mandatory

**Goal**
Everybody understands the pattern that all other features copy.

**Steps**
1. Presenter opens `TeamController`, `TeamService`, `TeamRepository`, `Team`, `TeamRequest`, `TeamDto` and `frontend/src/api/teams.ts`.
2. With SQL logging on, create a team with `curl` or the browser and follow the log: HTTP, controller, service transaction, SQL INSERT.
3. Show what happens with an invalid body (400), an unknown id (404), a duplicate name (409): where does each response come from? (`GlobalExceptionHandler`).
4. Show `SecurityConfig`: which URL needs which role, and why POST needs the CSRF header.
5. Each person writes 3 sentences in the task: what is a DTO, what does `@Transactional` do, what does `ddl-auto: validate` do.

**Done when**
- [ ] Everyone posted their 3 sentences
- [ ] Questions that stayed unclear are written as ClickUp tasks or README notes

**Learn first:** README section 8, "How a request travels".
**Pitfalls:** presenting code line by line without running it. Run it.

---

## Backend

### S1-05 · Users CRUD API (HR only)
**Area:** Backend · **Owner:** Backend-1 · **Estimate:** 8 h · **Priority:** Urgent · **Depends on:** S1-02 · **Tags:** mandatory, scenario-1

**Goal**
HR can create, list, read, update and delete users. Passwords are stored as BCrypt hashes and are never sent back.

**Where**
New: `UserController` (`/api/hr/users`), `UserService`, DTOs in `web/dto/`. Existing: `AppUser`, `UserRepository`, `PasswordEncoder` bean.

**Steps**
1. Define records: `UserDto(id, email, fullName, role, teamId, hireDate, paidLeaveBalance, active, seniorityYears)`, `UserCreateRequest(email, fullName, password, role, teamId, hireDate, paidLeaveBalance)`, `UserUpdateRequest(...)` (no password, or optional).
2. Validation annotations: `@Email`, `@NotBlank`, `@Size(min = 8)` for the password, `@PositiveOrZero` for the balance, `@NotNull` for role and hire date.
3. `UserService`: hash with `passwordEncoder.encode`, check the team exists (HR users have no team, others must have one), compute `seniorityYears` with the injected `Clock` (`Period.between(hireDate, LocalDate.now(clock)).getYears()`).
4. Endpoints: `GET /` (optional `?teamId=`), `GET /{id}`, `POST /` (201), `PUT /{id}` (a blank password means "unchanged"), `DELETE /{id}` (204).
5. Errors: duplicate email gives 409, unknown id 404, deleting a user who has requests gives 409 with a clear message (use `GlobalExceptionHandler`).
6. Add `UserDto` and the request types to `frontend/src/api/types.ts`, and `frontend/src/api/users.ts`.
7. Unit-test `UserService` with Mockito: the stored hash differs from the plain password and `matches()` is true; the DTO has no password field.

**Done when**
- [ ] CRUD works with `curl` or the UI as Omar
- [ ] `password_hash` in MySQL starts with `$2a$`
- [ ] No response ever contains a password or hash
- [ ] Duplicate email returns 409, unknown id 404, invalid body 400
- [ ] `types.ts` and `users.ts` updated in the same PR

**Learn first:** DTO vs entity; BCrypt (salted, slow on purpose); Bean Validation.
**Pitfalls:** returning the `AppUser` entity (leaks the hash); using `LocalDate.now()` instead of the `Clock`; forgetting that updating without a password must keep the old hash.
**Out of scope:** change-password screen, password reset.

---

### S1-06 · Holidays CRUD API
**Area:** Backend · **Owner:** Backend-2 · **Estimate:** 5 h · **Priority:** High · **Depends on:** S1-02 · **Tags:** mandatory, scenario-1

**Goal**
HR enters public holidays. Every logged-in user can read them (the calendar and the working-day count need them).

**Steps**
1. DTOs: `HolidayDto(date, label)`, `HolidayRequest(date, label)`.
2. `HolidayService` over the existing `HolidayRepository` (the primary key is the date).
3. Read: `GET /api/holidays?year=2027` for any authenticated user, ordered by date.
4. Write: `POST /api/hr/holidays`, `PUT /api/hr/holidays/{date}` (label only), `DELETE /api/hr/holidays/{date}`, HR only.
5. Duplicate date gives 409. A malformed date gives 400. A missing date on DELETE gives 404.
6. Update `types.ts` and add `frontend/src/api/holidays.ts`.
7. Write down the open question for Sprint 2 in ClickUp: what happens to existing requests when a holiday is added or removed afterwards?

**Done when**
- [ ] Léa can `GET /api/holidays?year=2027` but gets 403 on `POST /api/hr/holidays`
- [ ] 25 Jul and 13 Aug 2027 can be created, one wrong holiday can be deleted
- [ ] Error cases return the right status and a JSON message

**Learn first:** path variable of type `LocalDate` (`@DateTimeFormat`), why the PK is a date.
**Pitfalls:** time zones (use `LocalDate` only, never `Date`); putting the read endpoint under `/api/hr/` so employees cannot reach it.

---

### S1-07 · Role protection for pages and API
**Area:** Backend · **Owner:** Backend-2 · **Estimate:** 4 h · **Priority:** High · **Depends on:** S1-02 · **Tags:** mandatory, scenario-1

**Goal**
Scenario 1 asks that Léa cannot open a manager or HR screen directly. The API is already protected; this task protects the **HTML pages** too.

**Decision to apply:** HR pages live in `frontend/hr/` (URL `/hr/...`), manager pages in `frontend/manager/` (URL `/manager/...`), mirroring `/api/hr/**` and `/api/manager/**`.

**Steps**
1. Add to `SecurityConfig`, before `anyRequest()`: `/hr/**` requires `HR`; `/manager/**` requires `MANAGER` or `HR`.
2. Check unauthenticated browser access to `/hr/x.html` redirects to `/login.html`, and Léa gets 403.
3. Add a simple `403` handling for pages (a plain page or a redirect to `/` with a message). Keep it simple.
4. Document in `CONTRIBUTING.md`: where to put a new page, and that every new HTML page must also be added to `rollupOptions.input` in `vite.config.ts`.
5. Tell Frontend-1 and Frontend-2 the folder convention on the first day.

**Done when**
- [ ] After `pnpm build` and `mvn spring-boot:run`: Léa gets 403 on `/hr/teams.html`, Omar gets the page, anonymous is redirected to login
- [ ] The rule is written in `CONTRIBUTING.md`

**Learn first:** how `requestMatchers` order works (first match wins).
**Pitfalls:** putting a broad `permitAll` before the role rules; testing only in the Vite dev server, which does not apply Spring rules (the page JS guard in S1-14 covers dev).

---

### S1-08 · Security tests: the role matrix
**Area:** Backend · **Owner:** Backend-1 · **Estimate:** 5 h · **Priority:** High · **Depends on:** S1-05, S1-07 · **Tags:** mandatory, scenario-1

**Goal**
Automated proof that each role only reaches what it should, without needing MySQL.

**Steps**
1. Create `SecurityRulesTest` with `@WebMvcTest(TeamController.class)`, `@Import(SecurityConfig.class)` and `@MockitoBean TeamService`.
2. Write the matrix as parameterized tests (JUnit `@ParameterizedTest`):

   | Request | anonymous | EMPLOYEE | MANAGER | HR |
   |---|---|---|---|---|
   | GET `/api/hr/teams` | 401 | 403 | 403 | 200 |
   | POST `/api/hr/teams` (with CSRF) | 401 | 403 | 403 | 201 |
   | GET `/api/manager/anything` | 401 | 403 | not 403 | not 403 |

3. Use `@WithMockUser(roles = "EMPLOYEE")` and `.with(csrf())` for POST.
4. Add one test proving a **POST without the CSRF token is refused (403)** even for HR.
5. Add the same matrix for the users and holidays controllers when they exist.
6. Make sure CI runs these tests (`mvn verify`).

**Done when**
- [ ] The matrix above is covered and green
- [ ] The tests run without Docker or MySQL
- [ ] Removing a role rule in `SecurityConfig` makes a test fail (try it once)

**Learn first:** `@WebMvcTest` (loads only the web layer), `MockMvc`, mocking beans.
**Pitfalls:** forgetting `.with(csrf())`; a test passing for the wrong reason (check the status, not only "not 200").

---

### S1-09 · Bootstrap admin and Scenario 1 seed data
**Area:** Infra · **Owner:** Infra (Backend-2 reviews) · **Estimate:** 4 h · **Priority:** High · **Depends on:** S1-03 · **Tags:** mandatory, scenario-1

**Goal**
Two start modes: an **empty** system with only Omar (so you can create everything through the UI, as the scenario says), and a **dev** mode with all Scenario 1 data.

**Steps**
1. Split `DevDataSeeder`: a `BootstrapAdmin` component creates Omar (HR) when the `users` table is empty, in **every** profile. Password from an environment variable `ADMIN_INITIAL_PASSWORD` (default for local dev only).
2. Keep `DevDataSeeder` for the profile `dev`: team Support (min 4), Nadia, Léa, Karim, Sonia, Paul with balances and seniority, and the two holidays. It must run only if Omar's seed did not already create the data.
3. Add a profile `bootstrap` (only Omar). Document: `SPRING_PROFILES_ACTIVE=bootstrap mvn spring-boot:run`.
4. Seed the two **approved paid leaves of August 2026** (Karim 10-14 Aug, Paul 17-21 Aug) with plain SQL through `JdbcTemplate`: one `leave_requests` row (`status = APPROVED`, `working_days = 5`, `decided_by` = Nadia) plus 5 `absence_days` rows each. **Do not deduct their balances** (the balances in the PDF already include them). They drive the "rotation" score in Scenario 5.
5. Document the two modes in the README (short section).

**Done when**
- [ ] `bootstrap` mode: only Omar exists, he can log in
- [ ] `dev` mode: all 6 users, the team, the 2 holidays and the 2 August 2026 leaves exist
- [ ] Restarting the app does not create duplicates
- [ ] No password hash is stored in the repo

**Learn first:** Spring profiles; `CommandLineRunner`; idempotent seeding.
**Pitfalls:** seeding with the same email twice (unique constraint); August 2026 dates fall in the past relative to the Sprint 1 date, so skip notice checks in seeding code.
**Note:** entering these 2026 leaves through the UI is Sprint 2 (needs the request form).

---

## Algorithms

### S1-10 · Working days: holidays from the database
**Area:** Algorithms · **Owner:** Algorithms · **Estimate:** 5 h · **Priority:** High · **Depends on:** S1-06 · **Tags:** mandatory, scenario-2

**Goal**
Count working days using the holidays HR entered. `WorkingDayCalculator` stays plain Java.

**Steps**
1. Keep `WorkingDayCalculator` free of Spring. Add tests for the edge cases: start equals end; a weekend-only range (0 days); a range that starts on a holiday; a range crossing a year end; very long ranges.
2. Add `WorkingDayService` (Spring) that loads the holidays for the needed years from `HolidayRepository`, builds a `WorkingDayCalculator` and exposes `countWorkingDays(start, end)`.
3. Add `GET /api/working-days?start=2027-08-09&end=2027-08-13` returning `{ "workingDays": 4 }` for any logged-in user. The form will use it for a live preview in Sprint 2.
4. Test the PDF numbers with the holidays in the database (use a mocked repository): Léa 4, Karim 3, Paul 9, Sonia 4, July 2027 = 22.

**Done when**
- [ ] All PDF numbers above are asserted in tests
- [ ] The endpoint returns the right count for a request made after adding a holiday
- [ ] `domain/calc` has no Spring or JPA import

**Learn first:** unit testing with JUnit 5; why logic stays in `domain/`.
**Pitfalls:** off-by-one at the end date (both ends are included); reloading all holidays on every call (fine for now, note it for later).

---

### S1-11 · Rule framework and the first two rules
**Area:** Algorithms · **Owner:** Algorithms · **Estimate:** 6 h · **Priority:** Medium · **Depends on:** S1-10 · **Tags:** should, scenario-4

**Goal**
Prepare Sprint 2: the shape of a business rule, tested in plain Java.

**Steps**
1. In `domain/rule/`: `record Violation(String ruleCode, String message)` and `interface Rule { Optional<Violation> check(RequestContext ctx); }`, where `RequestContext` is a small record (type data, start, end, working days, today, balance...). Use the injected `Clock` value as `today`, never `LocalDate.now()`.
2. `NoticePeriodRule`: paid leave needs 7 days notice, other types none.
3. `MaxDurationRule`: paid leave over 15 consecutive working days is refused.
4. Tests from the PDF: a paid leave starting in 3 days is refused (`NOTICE_PERIOD`); sick leave already started is accepted; 16 working days refused, 15 accepted.
5. Write the planned rule list in ClickUp with one task per rule for Sprint 2: balance, overlap, justification, self-approval, coverage alert.

**Done when**
- [ ] Both rules are tested at their limits (exactly 7 days, exactly 15 days)
- [ ] No Spring import in `domain/rule`
- [ ] Sprint 2 rule tasks exist in ClickUp

**Learn first:** `Optional`, records, boundary-value testing.
**Pitfalls:** counting notice in calendar days vs working days (the PDF says 7 days; write down your reading as a decision); rules that mutate state (they must only return a verdict).

---

### S1-12 · Stretch: coverage calculation as a pure function
**Area:** Algorithms · **Owner:** Algorithms · **Estimate:** 4 h · **Priority:** Low · **Depends on:** S1-10 · **Tags:** stretch, scenario-3

**Goal**
A head start on the hardest part of Scenario 3.

**Steps**
1. `CoverageCalculator.presentCount(teamSize, absentOnDay)` and `daysBelowMinimum(teamSize, minStaff, existingAbsences, newRange)` returning the list of days where presence would drop below the minimum.
2. Test with Scenario 3: Support has 5 people, minimum 4; Karim absent 26-30 Jul; Sonia asks 28 Jul to 2 Aug; expected days below minimum: 28, 29, 30 Jul, **not** 2 Aug.

**Done when**
- [ ] The Scenario 3 example is a passing test
- [ ] Only working days are considered

**Learn first:** read Scenario 3 in `docs/scenarios.md` twice.
**Pitfalls:** counting the manager in the team size (Nadia counts as one of the 5); counting weekends as days.

---

## Frontend

### S1-13 · App shell and layout
**Area:** Frontend · **Owner:** Frontend-1 · **Estimate:** 6 h · **Priority:** High · **Depends on:** S1-02 · **Tags:** mandatory

**Goal**
One shared layout (topbar, side navigation, content area) that every page reuses.

**Steps**
1. Create `src/layout/shell.ts` exporting `renderShell(options, content)` that builds the topbar (app name, user name and role, logout) and a side navigation.
2. Create `src/layout/nav.ts`: a typed list `{ label, href, roles }`. Initially: Home (all), Teams / Users / Holidays (HR), later Calendar, Requests, Dashboard.
3. Highlight the current page, filter links by the user's role, collapse the nav under 800 px (CSS only).
4. Add a "skip to content" link and use `<nav>`, `<main>` landmarks.
5. Styles: use `layout.css` and the tokens only. No raw hex or pixel values.
6. Refactor `index.html` and `main.ts` to use the shell. Document in a short comment how to create a new page (HTML shell, `rollupOptions.input`, script).

**Done when**
- [ ] A new page needs about 10 lines to get the shell
- [ ] Nav shows different links for Omar, Nadia and Léa
- [ ] Works at 360 px and 1280 px width
- [ ] No `innerHTML` with data

**Learn first:** CSS Grid and Flexbox; the CSS rules in `AGENTS.md`.
**Pitfalls:** hard-coding role checks inside the shell (use the `roles` field); forgetting to register new HTML files in `vite.config.ts`.

---

### S1-14 · Authentication flow and page guard
**Area:** Frontend · **Owner:** Frontend-2 · **Estimate:** 5 h · **Priority:** High · **Depends on:** S1-07 · **Tags:** mandatory, scenario-1

**Goal**
Reliable login and logout, and pages that refuse the wrong role in the browser too (the server remains the real protection).

**Steps**
1. `src/auth/session.ts`: `requireUser()` calls `/api/auth/me` once and caches the result; `requireRole(roles)` redirects to `/` with a message when the role is not allowed.
2. Login page: disable the button while sending, show specific messages (wrong credentials vs server unreachable), keep the focus in a sensible place, and redirect to `/` if already logged in (use a plain `fetch` for this check so the 401 redirect in `api()` does not loop).
3. Logout button clears state and goes to `/login.html`.
4. Call `requireRole(["HR"])` at the top of every `hr/*` page script.
5. Manual test as Léa: type `/hr/teams.html` directly. In dev (Vite) the guard redirects; in production Spring answers 403 (S1-07).

**Done when**
- [ ] Wrong password shows a clear message and no crash
- [ ] Léa cannot use an HR page even in dev mode
- [ ] Logout and login again works
- [ ] No redirect loop on the login page

**Learn first:** what a session cookie is; why client checks are only UX.
**Pitfalls:** trusting the browser guard as security; calling `api()` on the login page (it redirects on 401).

---

### S1-15 · Shared UI components: dialog, toast, form helpers
**Area:** Frontend · **Owner:** Frontend-2 · **Estimate:** 5 h · **Priority:** High · **Depends on:** S1-13 · **Tags:** mandatory

**Goal**
The small building blocks every admin page needs, written once.

**Steps**
1. `confirmDialog(message): Promise<boolean>` built on the native `<dialog>` with `showModal()`. Keyboard friendly (Escape cancels, focus on the safe button).
2. `showToast(message, kind)` that adds a `.toast` to a fixed `.toast-area` (`aria-live="polite"`), auto-dismissed after a few seconds.
3. `showFormError(form, error)` that maps an `ApiException` (message, rule) to a visible text near the form.
4. Add `.table`, `.table--sticky-header` and `.dialog__actions` to `components.css` (tokens only).
5. A short `docs/frontend-components.md` with one usage example each.

**Done when**
- [ ] Each component is used by at least one page (S1-16 to S1-18)
- [ ] All text is set with `textContent`
- [ ] Works with keyboard only

**Learn first:** the `<dialog>` element; ARIA live regions.
**Pitfalls:** `innerHTML` for messages (XSS); toasts stacking forever; a dialog without a visible focus outline.

---

### S1-16 · Teams admin page (HR)
**Area:** Frontend · **Owner:** Frontend-1 · **Estimate:** 6 h · **Priority:** High · **Depends on:** S1-13, S1-14, S1-15 · **Tags:** mandatory, scenario-1

**Goal**
HR creates, edits and deletes teams from the UI. This is also the model page for the next two.

**Steps**
1. Files: `frontend/hr/teams.html`, `src/pages/teams.ts`. Register the HTML in `vite.config.ts`.
2. Table: name, minimum staff, actions. Loading state, empty state, error state.
3. Create/edit in a dialog with validation messages (name required, minimum >= 0). Client checks are UX only.
4. Delete asks `confirmDialog`; a 409 ("still in use") shows a readable toast.
5. Use `api/teams.ts` and typed DTOs; no `any`.

**Done when**
- [ ] Create "Support" with minimum 4, rename it, delete a test team
- [ ] Errors from the server appear as readable messages
- [ ] Works only for HR (Léa is blocked)
- [ ] `pnpm typecheck` passes

**Learn first:** DOM creation with `createElement`; `async/await` error handling.
**Pitfalls:** rebuilding the table with `innerHTML`; forgetting to refresh the list after a change.

---

### S1-17 · Users admin page (HR)
**Area:** Frontend · **Owner:** Frontend-2 · **Estimate:** 8 h · **Priority:** High · **Depends on:** S1-05, S1-15, S1-16 · **Tags:** mandatory, scenario-1

**Goal**
HR manages all users, including leave balances. This page drives most of Scenario 1.

**Steps**
1. Files: `frontend/hr/users.html`, `src/pages/users.ts`; copy the pattern from the Teams page.
2. Table: name, email, role badge, team name (join with the teams list), balance, seniority, active.
3. Dialog fields: full name, email, password (create only; on edit "leave blank to keep"), role, team (disabled when role is HR), hire date (date input, ISO string), paid leave balance (step 0.5).
4. Edit and delete with confirmation. A 409 on duplicate email shows under the email field.
5. Optional filter by team.

**Done when**
- [ ] Create the 5 employees of Scenario 1 with their balances and hire dates
- [ ] Change Léa's balance then restore 10
- [ ] Password is never displayed or prefilled
- [ ] Role and team combinations are validated (an employee must have a team)

**Learn first:** HTML date inputs and ISO date strings; why we avoid `new Date("YYYY-MM-DD")`.
**Pitfalls:** sending the password on edit when blank; showing raw role strings instead of friendly labels.

---

### S1-18 · Holidays admin page (HR)
**Area:** Frontend · **Owner:** Frontend-1 · **Estimate:** 5 h · **Priority:** Medium · **Depends on:** S1-06, S1-15 · **Tags:** mandatory, scenario-1

**Goal**
HR enters the public holidays each year (religious holidays change every year).

**Steps**
1. Files: `frontend/hr/holidays.html`, `src/pages/holidays.ts`.
2. Year selector (defaults to the current year), list sorted by date with the weekday name.
3. Add (date + label), edit label, delete with confirmation. Show a gentle hint when the date falls on a weekend.
4. Duplicate date shows a readable error.

**Done when**
- [ ] 25 Jul and 13 Aug 2027 added; a holiday added by mistake is deleted
- [ ] The list refreshes after every change
- [ ] Employees can read holidays later through `GET /api/holidays` (checked in S1-19)

**Learn first:** `Intl.DateTimeFormat` for weekday names (display only, never for logic).
**Pitfalls:** time zone shifts when parsing dates; mixing the year of the list and the year of the form.

---

## Quality and closing

### S1-19 · Scenario 1 end-to-end verification
**Area:** Quality · **Owner:** Infra leads, all take a part · **Estimate:** 4 h · **Priority:** Urgent · **Depends on:** S1-05 to S1-09, S1-14, S1-16 to S1-18 · **Tags:** mandatory, scenario-1

**Goal**
Prove Scenario 1 from the PDF on a fresh database.

**Steps**
1. `docker compose down -v`, then start with `SPRING_PROFILES_ACTIVE=bootstrap` (only Omar).
2. As Omar, through the UI: create the team Support (minimum 4); create Nadia (manager), Léa, Karim, Sonia, Paul with balances and hire dates; add the two holidays; add a wrong holiday and delete it; change Léa's balance and set it back to 10.
3. Log in as each role. As Léa, type the HR and manager page URLs directly (dev mode and production build).
4. Check the database: no readable password, creation and changes persisted (`SELECT` in MySQL).
5. Tick every box of Scenario 1 in `docs/scenarios.md`. Record the date and who verified it.
6. File each defect found as a ClickUp task.

**Done when**
- [ ] Create, update and delete are all verified for teams, users and holidays
- [ ] Each role only sees its screens, and Léa is blocked on direct URLs
- [ ] `password_hash` shows BCrypt strings only
- [ ] The August 2026 leaves step is marked "Sprint 2" (needs the request form), with the seed covering it meanwhile

**Learn first:** Scenario 1 in `docs/scenarios.md`.
**Pitfalls:** verifying on a database that already holds seed data; testing only in dev mode.

---

### S1-20 · Sprint demo, retrospective, README updates
**Area:** Quality · **Owner:** all · **Estimate:** 2 h each · **Priority:** Medium · **Tags:** mandatory

**Steps**
1. 30-minute demo: each person shows what they built and explains one thing (a request path, a test, a CSS rule).
2. 20-minute retro: what worked, what blocked us, one change for Sprint 2. Write it in a ClickUp Doc.
3. Update the README troubleshooting table with every new problem.
4. Rotate roles for Sprint 2 (everyone touches both backend and frontend over the project).

**Done when**
- [ ] Every member explained one thing in the demo
- [ ] Retro notes and role rotation are in ClickUp
- [ ] README troubleshooting updated

---

### S1-21 · Plan Sprint 2 (Scenarios 2 to 4)
**Area:** Quality · **Owner:** Infra + Algorithms lead, all contribute · **Estimate:** 3 h · **Priority:** Medium · **Depends on:** S1-11 · **Tags:** mandatory

**Steps**
1. Read Scenarios 2, 3 and 4 together. List every check as a ClickUp subtask.
2. One task per rule: balance, overlap, notice period, justification, self-approval, coverage alert; plus: request entity and endpoint, approval flow with balance deduction, cancellation, request form, calendar view.
3. Decide the open questions and record them in a Doc: how notice is counted, whether Nadia counts in team size, how holidays added later affect existing requests.
4. Assign owners with the rotated roles and estimate in hours.

**Done when**
- [ ] Sprint 2 list exists with owners, estimates and dependencies
- [ ] The decision Doc exists

---

## Risks to watch in Sprint 1

| Risk | Early sign | Response |
|---|---|---|
| Setup eats the week | Someone still cannot run the app on Tuesday | Pair them with Infra; fix the README the same day |
| Backend blocks frontend | Pages wait for APIs | Frontend codes against the typed API contract (`types.ts`) and mocks until the PR merges |
| Big PRs | Reviews wait for days | One task per PR, under about 300 lines |
| Migration edits | Someone changes the merged SQL | Only new `V<timestamp>` files after the merge of S1-03 |
| Unexplained copied code | A reviewer asks, nobody can answer | Do not merge until the author can explain it |
