# ClickUp setup

GitHub = code (branches, PRs, CI). ClickUp = planning. Do not duplicate tasks in GitHub Issues.

## Link them
- ClickUp -> Settings -> Integrations -> GitHub.
- Task ID in branch and PR title (`CU-xxxx`), see CONTRIBUTING.md.

## Structure
```
Space: Absence Manager
 Folder: Delivery   -> Lists: Sprint 1, Sprint 2, Sprint 3, Sprint 4
 Folder: Scenarios  -> List: 7 scenarios (docs/scenarios.md checks as checklists)
 Folder: ML         -> List: 6 CRISP-DM phases (only after the 7 scenarios pass)
 Folder: Docs       -> Report, README, demo video, slides
 Docs: meeting notes, decisions, API contract
```
Statuses: To do, In progress, In review, Testing, Done.
Custom fields: Area (Backend, Frontend, Algorithms, Infra, ML), Scenario (1-7). Tags: `mandatory`, `optional`, `blocked`.

## Sprint 1 tasks (week 1)
| Task | Area | Done when |
|---|---|---|
| Push boilerplate, branch protection, CI green | Infra | clean clone runs with the 3 README commands |
| Another teammate follows the README alone, fix gaps | Infra | no help needed |
| Shared layout (topbar, content area) + CSS owner | Frontend | all pages reuse it |
| Login page + `me` call + role-based menu | Frontend | login works for 3 roles |
| Users CRUD (HR) endpoint + page | Backend | create/update/delete, BCrypt hash in DB |
| Holidays CRUD (HR) endpoint + page | Backend | create/update/delete |
| Teams page (uses existing endpoint) | Frontend | CRUD from the UI |
| Role tests: Léa gets 403 on `/api/hr/**` and `/api/manager/**` | Backend | tests green |
| Seed Scenario 1 data incl. 2026 leaves (tables already exist in the baseline schema) | Infra | scenario 1 data loads |
| WorkingDayCalculator tests extended (edge cases) | Algorithms | green |
| Scenario 1 checklist verified end to end | All | all boxes ticked |

## Justification documents (RustFS) tasks
| Task | Area | Done when |
|---|---|---|
| Start RustFS with `docker compose up -d`, open the console on :9001 | Infra | bucket `justifications` appears after the first upload |
| Multipart request endpoint: validate rules, then upload, then save | Backend | request saved with file key, no file stored when rejected |
| File checks: size, type by magic bytes, random key | Backend | tests green with InMemoryFileStorage |
| Download endpoint for team manager and HR only + audit DOWNLOAD | Backend | Léa and colleagues get 403, manager and HR get the file |
| File input on the request form + download link on the manager view | Frontend | works for sick, birth and bereavement leave |

## Weekly rhythm
Monday 30 min planning; mid-week 10 min blockers; Friday 30 min demo (each person explains one thing).
Decisions go in a ClickUp Doc ("We chose sessions instead of JWT, because...").

## Optional features (choose 1 or 2 and mark them)
SSE notifications, alternative dates, `.ics` export, audit log, max duration 15 days.
