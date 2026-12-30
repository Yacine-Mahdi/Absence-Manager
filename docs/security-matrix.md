# Sprint 2 security matrix

**URL-level security** is enforced by `SecurityConfig` (session cookie + CSRF, role matchers).
It answers: *which role may reach this URL at all?*

**Data-level security** is enforced in the service layer (owner/team checks).
It answers: *which rows may this caller see or change?* A 404 is returned when a row exists
but is not theirs to see, so existence is never leaked.

Every POST and PATCH requires the `X-XSRF-TOKEN` header; without it Spring Security returns 403.

| Method | URL | Anonymous | EMPLOYEE | MANAGER | HR | Data-level rule |
|---|---|---|---|---|---|---|
| GET | `/api/leave-types` | 401 | 200 | 200 | 200 | none |
| GET | `/api/requests/mine?status=` | 401 | 200 | 200 | 403 | own requests only |
| GET | `/api/requests/{id}` | 401 | 200 | 200 | 200 | requester, their team manager, HR; else 404 |
| GET | `/api/manager/requests?status=PENDING` | 401 | 403 | 200 | 200 | manager: own team, excluding own requests; HR: manager requests |
| GET | `/api/team/absences?from=&to=&teamId=` | 401 | 200 | 200 | 200 | own team for E/M, `teamId` only for HR; confidential type becomes `ABSENT` for colleagues |
| GET | `/api/notifications?unreadOnly=true` | 401 | 200 | 200 | 200 | own rows only (S2-12) |
| POST | `/api/requests` | 401 | 201* | 201* | 201* | HR refused at service level (403, S2-08) |
| POST | `/api/requests/{id}/cancel` | 401 | 200 | 200 | 200 | requester or HR; else 404 (S2-11) |
| POST | `/api/manager/requests/{id}/approve` | 401 | 403 | 200 | 200 | team manager or HR, no self-approval; else 403/404 (S2-10) |
| POST | `/api/manager/requests/{id}/reject` | 401 | 403 | 200 | 200 | team manager or HR, no self-approval; else 403/404 (S2-10) |
| POST | `/api/notifications/{id}/read` | 401 | 204 | 204 | 204 | own row only (S2-12) |
| POST | `/api/notifications/read-all` | 401 | 204 | 204 | 204 | own rows only (S2-12) |
| PATCH | `/api/hr/users/{id}/active` | 401 | 403 | 403 | 200 | last-HR guard (S2-04) |

`201*` in the table denotes the URL-level matrix result where role checks happen in the service layer;
the final status codes are those of `docs/api-sprint-2.md` section 3.

## Tests

- `src/test/java/tn/school/absence/web/SecurityMatrixTest.java`: table-driven URL role matrix and CSRF check per POST.
- `src/test/java/tn/school/absence/service/DataLevelSecurityTest.java`: `@IntegrationTest` + `TestData` (S2-03 harness, real services) for cross-user/cross-team 404 and visibility masking (`ABSENT` for SICK, no justification reference for colleagues).
- `src/test/java/tn/school/absence/web/SecurityRulesTest.java`: earlier role-matrix tests for Sprint 1 endpoints and S2-09 read endpoints.
