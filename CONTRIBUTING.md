# Contributing

## Git workflow

- `main` is protected: merge only through a pull request with 1 review and green CI
  (GitHub: Settings -> Branches -> Add rule: require PR, require approvals, require status checks `backend` and `frontend`).
- Short-lived branches named with the ClickUp task ID: `feat/CU-86abc12-leave-form`, `fix/CU-86abc34-notice-rule`.
- PR title starts with the task ID: `CU-86abc12 Add leave request form`.
- Small PRs (under about 300 lines): one slice or one rule each. Squash merge.
- Merge or rebase `main` into your branch every day.
- Commit prefixes: `feat:`, `fix:`, `test:`, `docs:`, `chore:`.
- Review checklist: tests present, no edited migration, migration named with a timestamp, no new dependency, no `innerHTML` with data,
  no API/user data in `href`/`src`, DTO and `types.ts` changed together, role checks on the server,
  shared frontend helpers reused (and documented in `docs/frontend-components.md` when new).

## Frontend shared components
Before writing DOM code, read [docs/frontend-components.md](docs/frontend-components.md). It lists the helpers every page
uses (`el()` to create elements, `confirmDialog()`, toasts, form errors) with one example each.
- Create elements with `el()` from `frontend/src/dom.ts`, not with `innerHTML`.
- Do not write a second version of an existing helper. If one is missing a feature, extend it in its own small PR.
- A new shared component gets its section in `docs/frontend-components.md` in the same PR.

## Flyway rules (most common source of broken databases)

The whole baseline schema is ONE file: `V202611051500__initial_schema.sql`. New migrations are only for changes found while building.

1. Never edit a migration that is merged. Add a new file.
2. Name: `V<YYYYMMDDHHmm>__short_description.sql`, digits only in the version, two underscores before the description.
   Create one with: `touch src/main/resources/db/migration/V$(date +%Y%m%d%H%M)__add_leave_requests.sql`
3. No number to ask for: the timestamp keeps names unique. `spring.flyway.out-of-order=true` lets a migration that is merged later but has an older timestamp still run.
4. If your migration depends on a teammate's unmerged one (for example a foreign key to their new table), merge theirs first, then rename yours to a later timestamp **before** you merge.
5. Rename only while the file exists on your branch alone. After merge, never rename or edit.
6. Update the JPA entity in the same PR (`ddl-auto: validate` fails at startup if entity and table disagree).
7. Before merging, prove the whole chain works from scratch:
   `docker compose down -v && docker compose up -d && mvn spring-boot:run`
8. Dev test data goes in `DevDataSeeder`, not in migrations. Only reference data (like `leave_types`) belongs in SQL.
9. Local database broken or checksum mismatch on your machine: `docker compose down -v`, start again.
10. Mention the new migration in the PR description and the team chat.

## Definition of done (every task)

- Merged through a reviewed PR with CI green
- The related scenario test passes
- Works on a clean clone following the README

## Secrets

Never commit `.env`, real passwords, API keys or SMTP credentials. Seed passwords are for local development only.
If a secret is committed by mistake, rotate it: deleting the file later does not remove it from Git history.

## Frontend Pages Organization

### HTML pages location

All new HTML pages must follow this folder convention:

- **HR pages:** `frontend/hr/`
- **Manager pages:** `frontend/manager/`
- **Public pages:** Follow the existing frontend structure.

### Vite configuration

Every new HTML page must also be declared in `rollupOptions.input` in `vite.config.ts`.
This is required so that Vite includes the page in the production build.

### Example

When adding a new HR page:

1. Create the HTML file in `frontend/hr/`.
2. Add the page to `rollupOptions.input` in `vite.config.ts`.
3. Verify that the page is included in the production build.

The same convention applies to Manager pages.
