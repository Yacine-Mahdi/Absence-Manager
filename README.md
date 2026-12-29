# Absence & Leave Management

Mini-project "Gestion et optimisation des absences et des congés".
Employees request leave, managers approve it, HR follows absenteeism.

**Stack:** Spring Boot 3.5 (Java 25) · MySQL 8 · RustFS (file storage) · Mailpit (test emails) · TypeScript + Vite frontend with plain CSS.

> This README is written for beginners. Follow it from top to bottom the first time.
> If you get stuck, check [Troubleshooting](#7-troubleshooting) before asking for help, and **add the fix there** when you solve a new problem.

---

## Contents
1. [What runs where](#1-what-runs-where)
2. [Install the tools (once)](#2-install-the-tools-once)
3. [Get the code](#3-get-the-code)
4. [First run, step by step](#4-first-run-step-by-step)
5. [Everyday workflow](#5-everyday-workflow)
6. [Useful commands](#6-useful-commands)
7. [Troubleshooting](#7-troubleshooting)
8. [Project layout](#8-project-layout)
9. [Team rules and documents](#9-team-rules-and-documents)

---

## 1. What runs where

Four programs run on your machine at the same time. Docker runs the first group, you start the other two yourself.

```
 Your browser  ->  http://localhost:5173   Frontend (Vite dev server)  ── you start it
                          │  forwards /api, /login, /logout
                          v
                   http://localhost:8080   Backend (Spring Boot)       ── you start it
                          │
        ┌─────────────────┼──────────────────┬─────────────────┐
        v                 v                  v                 v
   MySQL :3306      RustFS :9000        Mailpit :1025     (all started by
   the database     uploaded documents  catches emails     "docker compose")
```

| Port | What | URL |
|---|---|---|
| 5173 | **The app you use in the browser during development** | http://localhost:5173 |
| 8080 | Backend API (and the built app in production mode) | http://localhost:8080 |
| 3306 | MySQL database | not a web page |
| 9000 | RustFS S3 API (the backend talks to it) | not a web page |
| 9001 | RustFS web console | http://localhost:9001 |
| 8025 | Mailpit: read every email the app "sends" | http://localhost:8025 |

Why the frontend and backend are separate in development: Vite gives instant reloads when you edit the frontend, and it forwards API calls to Spring, so the browser sees one address and login cookies just work.

---

## 2. Install the tools (once)

| Tool | Version | Check it with | Where to get it |
|---|---|---|---|
| Git | any recent | `git --version` | https://git-scm.com |
| JDK (Java) | **25** | `java -version` | Temurin 25: https://adoptium.net |
| Maven | 3.9+ | `mvn -version` | https://maven.apache.org (or your package manager) |
| Node.js | **24** | `node -v` | https://nodejs.org, or `nvm` (see below) |
| pnpm | **12** | `pnpm -v` | comes with Node through Corepack, see below |
| Docker with Compose | recent | `docker compose version` | Docker Desktop: https://www.docker.com |
| An editor | | | IntelliJ IDEA (best for Java) and/or VS Code |

**Check the versions.** The three that matter most:
```bash
java -version      # must say 25 (not 21, not 17)
node -v            # must say v24.x
docker compose version
```
`mvn -version` also prints which Java it uses. It must be 25 too.

**Windows tips**
- Install Docker Desktop and enable the **WSL 2** backend. Make sure Docker Desktop is **running** (whale icon) before using any `docker` command.
- Use PowerShell, Git Bash or the terminal inside your editor. The commands in this README work in all of them.
- If you have several Java versions, set `JAVA_HOME` to the JDK 25 folder.

**pnpm (the frontend package manager, instead of npm)**
```bash
corepack enable     # once per machine: makes the `pnpm` command available
pnpm -v
```
Corepack ships with Node 24 and installs the exact pnpm version written in `frontend/package.json` (`packageManager`). If `corepack enable` fails with a permission error, run the terminal as administrator, or install pnpm with `npm install -g pnpm`. **Never run `npm install` in `frontend/`**: it would create a second lockfile and different versions on different machines.

**Node with nvm (optional, handy if you have other Node versions)**
```bash
nvm install 24
nvm use 24        # in the frontend/ folder, "nvm use" reads frontend/.nvmrc
```

---

## 3. Get the code

```bash
git clone <URL-of-your-repo>
cd absence-manager
```
Open the `absence-manager` folder in your editor.

---

## 4. First run, step by step

You need **three terminals**, all opened in the project folder. Do the steps in this order.

### Step 1: Start the services (database, storage, mail catcher)

Terminal 1:
```bash
docker compose up -d
```
The first time, Docker downloads images, which can take a few minutes. `-d` means "in the background", so the terminal is free afterwards.

Check that they are running:
```bash
docker compose ps
```
You should see `mysql`, `rustfs` and `mailpit` with status **running** (mysql may say "healthy" after about 20 seconds). Wait until mysql is healthy before step 2.

### Step 2: Start the backend

Terminal 2 (still in the project root, the folder with `pom.xml`):
```bash
mvn spring-boot:run
```
The first run downloads many libraries, so be patient. Success looks like this in the log:
```
Successfully applied 1 migration to schema `absence`   <- Flyway created the tables
Tomcat started on port 8080
Started AbsenceApplication in ... seconds
```
Leave this terminal open. The backend runs as long as the terminal does. The first time, it also loads the demo data (see the logins below).

You will see lots of SQL in the log. That is intentional (`show-sql: true`), so you can learn what the code does.

### Step 3: Start the frontend

Terminal 3:
```bash
cd frontend
pnpm install       # first time only, and again when package.json changes
pnpm dev
```
Vite prints `Local: http://localhost:5173/`.

### Step 4: Open the app and log in

Open **http://localhost:5173** in your browser. You are sent to the login page.

Password for the demo users: `ChangeMe-dev1`.
Omar's password comes from `ADMIN_INITIAL_PASSWORD`; it defaults to `ChangeMe-dev1` for local development only.

| Email | Role | What they can do |
|---|---|---|
| omar@company.tn | HR | everything, including `/api/hr/**` |
| nadia@company.tn | Manager of Support | manager screens |
| lea@company.tn | Employee | own requests only |
| karim@company.tn | Employee | own requests only |
| sonia@company.tn | Employee | own requests only |
| paul@company.tn | Employee | own requests only |

After login you should see "Bonjour <name>" and a logout button. That means the whole chain works: browser, Vite, Spring, MySQL.

> These logins and passwords exist **only for local development**. Never use them anywhere else.

### Step 5: Check the other parts (once)

- **Database:** passwords must be stored hashed, never readable:
  ```bash
  docker compose exec mysql mysql -uapp -papp absence -e "SELECT email, role, LEFT(password_hash, 7) AS hash_start FROM users;"
  ```
  `hash_start` must show `$2a$10$` (BCrypt) for every user.
- **Permissions:** log in as Léa, then open http://localhost:5173/api/hr/teams in the browser. You must get **403 Forbidden**. Log in as Omar and the same address returns the team list as JSON.
- **RustFS console:** http://localhost:9001, login `rustfsadmin` / `rustfsadmin`. The `justifications` bucket appears after the first file upload.
- **Mailpit:** http://localhost:8025 shows emails sent by the app (none yet until the email feature exists).

If all of this works, your setup is done.

---

## 5. Everyday workflow

**Start of the day**
```bash
git pull                       # get your teammates' work
docker compose up -d           # services (no-op if already running)
mvn spring-boot:run            # terminal 2, keep open
cd frontend && pnpm install && pnpm dev   # terminal 3, keep open
```
`pnpm install` is quick when nothing changed. Run it after every `git pull` that touches `package.json` or `pnpm-lock.yaml`.

**While working**
- Edit **frontend** files: the browser reloads by itself.
- Edit **Java** files: stop the backend with `Ctrl+C` and run `mvn spring-boot:run` again (or run `AbsenceApplication` from IntelliJ, which restarts faster).
- Edit **SQL migrations**: see [CONTRIBUTING.md](CONTRIBUTING.md#flyway-rules-most-common-source-of-broken-databases). Never edit a migration that has been merged.

**End of the day**
- `Ctrl+C` in terminals 2 and 3.
- You can leave Docker running, or stop it:
  ```bash
  docker compose stop      # stops containers, keeps your data
  ```

**Before you open a pull request**
```bash
mvn test                          # backend tests
cd frontend && pnpm typecheck     # TypeScript check
```
Both must pass, or the pull request will be red on GitHub.

---

## 6. Useful commands

| I want to... | Command |
|---|---|
| Start database, storage, mail | `docker compose up -d` |
| See what is running | `docker compose ps` |
| Read the logs of one service | `docker compose logs mysql` (also `rustfs`, `mailpit`) |
| Stop services, keep data | `docker compose stop` |
| Stop and remove containers, keep data | `docker compose down` |
| **Reset everything** (deletes the database and uploaded files) | `docker compose down -v` then `docker compose up -d` |
| Open a MySQL prompt | `docker compose exec mysql mysql -uapp -papp absence` |
| Which migrations ran? | `SELECT version, description, success FROM flyway_schema_history;` (in the MySQL prompt) |
| Run backend tests | `mvn test` |
| Typecheck the frontend | `cd frontend && pnpm typecheck` |
| Add a frontend library | `cd frontend && pnpm add <package>` (ask the team first, then commit `pnpm-lock.yaml`) |

**Run the app the "production" way** (one program serves API and pages on port 8080, no Vite):
```bash
cd frontend && pnpm build            # writes into src/main/resources/static
cd .. && mvn package
java -jar target/absence-manager-0.0.1-SNAPSHOT.jar
```
Then open http://localhost:8080. Before submission, commit the built `src/main/resources/static/` folder (remove it from `.gitignore` in that commit) so graders do not need Node.

**Settings** live in `src/main/resources/application.yml`. Defaults work for local Docker. To override one, set an environment variable (for example `DB_URL`, `DB_USER`, `DB_PASSWORD`, `ADMIN_INITIAL_PASSWORD`, `STORAGE_ENDPOINT`), or copy `.env.example` to `.env` (never commit `.env`) and put plain `KEY=VALUE` lines there: Spring now imports that file too (`spring.config.import`). The `MYSQL_*` keys only configure the MySQL container; the backend datasource uses `DB_URL`, `DB_USER` and `DB_PASSWORD`. After changing Docker credentials, run `docker compose down -v` first.

### Tests

`mvn test` runs every test. Classes annotated `@IntegrationTest` (in `src/test/java/.../support/`) start a throw-away MySQL 8 container with Testcontainers, apply the real Flyway migrations and use profile `test`. **Docker must be running**; `docker compose up -d` is not needed for tests. The first run downloads the `mysql:8.4` image.

- Each test runs in a transaction that is rolled back, so tests never see each other's data.
- "Today" is fixed at Tue 1 Jun 2027 (`TestClock`). Move it with `testClock.setTo(LocalDate.of(2027, 8, 2))`; it is reset before each test.
- `TestData.seedSupportTeam()` inserts the team of `docs/scenarios.md` (Omar, Nadia, Léa, Karim, Sonia, Paul, holidays 25 Jul and 13 Aug 2027). Test users log in with `TestData.PASSWORD`.
- File storage is `InMemoryFileStorage`, never RustFS.

Run one class: `mvn test -Dtest=HarnessSmokeTest`.

**Podman instead of Docker** (Fedora Silverblue/Kinoite): enable the socket once with `systemctl --user enable --now podman.socket`, then before `mvn test`:
```bash
export DOCKER_HOST=unix:///run/user/$(id -u)/podman/podman.sock
export TESTCONTAINERS_RYUK_DISABLED=true
```

---

## 7. Troubleshooting

Read the **first** error line in the log. It is usually the real cause.

| Symptom | Likely cause and fix |
|---|---|
| `docker: command not found` or "Cannot connect to the Docker daemon" | Docker is not installed or not running. Start Docker Desktop and wait for it to be ready. |
| `Bind for 0.0.0.0:3306 failed: port is already allocated` | Another MySQL is using port 3306. Stop it, or change `"3306:3306"` to `"3307:3306"` in `docker-compose.yml` and set `DB_URL=jdbc:mysql://localhost:3307/absence`. Same idea for ports 9000, 9001, 8025. |
| `release version 25 not supported` or `invalid target release: 25` | Maven uses an older Java. Run `mvn -version`, install JDK 25 and set `JAVA_HOME` to it. |
| `Web server failed to start. Port 8080 was already in use` | A previous backend is still running. Stop it (`Ctrl+C` in that terminal, or close the IDE run window). |
| `Communications link failure` or `Connection refused` to MySQL | MySQL is not ready yet. Run `docker compose ps`, wait for it to be healthy, then start the backend again. |
| `Access denied for user 'app'` | The database volume was created earlier with different credentials. Reset: `docker compose down -v`, then `docker compose up -d`. |
| `Public Key Retrieval is not allowed` | Add `?allowPublicKeyRetrieval=true` to `DB_URL`. |
| Flyway: `checksum mismatch` or `Migration ... failed` | You edited an applied migration, or one failed halfway. On your own machine: `docker compose down -v`, start again. If the file was already merged, do **not** edit it: ask the team. |
| `Schema-validation: missing column [...]` | A Java entity has a field with no column. Fix the entity or add a migration. |
| `pnpm: command not found` | Run `corepack enable` (see section 2), or `npm install -g pnpm`. |
| `pnpm install` errors, or strange syntax errors in the frontend | Wrong Node version. Run `node -v` and use Node 24 (`nvm use 24`). Delete `frontend/node_modules` and run `pnpm install` again. |
| `ERR_PNPM_OUTDATED_LOCKFILE` | `package.json` and `pnpm-lock.yaml` disagree. Run `pnpm install` locally and commit the updated `pnpm-lock.yaml`. |
| Error or warning about build scripts / `allowBuilds` | `esbuild` is allowed in `frontend/pnpm-workspace.yaml`. If another package is blocked, run `pnpm approve-builds` in `frontend/` and commit the change to `pnpm-workspace.yaml`. |
| pnpm complains about an unknown config key | pnpm 11 and 12 reject unknown settings. pnpm settings go in `frontend/pnpm-workspace.yaml`, not in `package.json` or `.npmrc`. |
| `pnpm -v` shows another version than `12.11.2` | `frontend/package.json` pins the version (`packageManager`). Run `pnpm self-update 12.11.2`, or `corepack enable` and run the command again inside `frontend/`. |
| Login page shows "Email ou mot de passe incorrect" for a demo user | Backend not running, or the database is empty. Check terminal 2 and `docker compose ps`. Omar is created when the `users` table is empty (every profile); the other demo users only when the profile is `dev`. If you set `ADMIN_INITIAL_PASSWORD`, use that password for Omar. |
| Everything fails with 401 | You are not logged in, or your session expired. Open http://localhost:5173 again. |
| A POST, PUT or DELETE returns **403** | The CSRF cookie is missing. Always use http://localhost:5173 (not 8080) while developing, and send requests through `src/api/client.ts`. |
| Blank page after `pnpm build` and opening :8080 | Spring must allow `/assets/**` (see `SecurityConfig`), and the build output must exist in `src/main/resources/static`. |
| File upload fails with `StorageException` | RustFS is not running (`docker compose ps`), or the keys differ from the ones the container was created with (`docker compose down -v` resets them). |
| Strange line-ending warnings in Git on Windows | The repo has `.gitattributes`. Run `git config core.autocrlf false`. |

**Nuclear option** when nothing makes sense and you only have local data to lose:
```bash
docker compose down -v
docker compose up -d
mvn clean spring-boot:run
```

---

## 8. Project layout

```
absence-manager/
├── docker-compose.yml          MySQL, RustFS, Mailpit
├── pom.xml                     Java dependencies (Maven)
├── src/main/java/tn/school/absence/
│   ├── config/                 SecurityConfig, ClockConfig, BootstrapAdmin, DevDataSeeder
│   ├── domain/                 plain Java, NO Spring: calculator, rules, optimizer
│   ├── entity/                 JPA entities (one per table)
│   ├── repository/             database access
│   ├── service/                use cases, transactions
│   ├── web/                    controllers and dto/ (what the API sends and receives)
│   ├── security/               loads users for login
│   └── storage/                FileStorage interface + RustFS implementation
├── src/main/resources/
│   ├── application.yml         settings
│   └── db/migration/           Flyway: V202611051500__initial_schema.sql, then V<timestamp>__...
├── src/test/java/...           JUnit tests
├── frontend/
│   ├── index.html, login.html  the pages
│   ├── vite.config.ts          dev server + proxy to Spring
│   └── src/  api/  components/  pages/  styles/
└── docs/                       scenarios, AI rules, ClickUp plan
```

**How a request travels** (example: HR creates a team):
`browser` -> `frontend/src/api/teams.ts` -> `TeamController` (checks HR role, validates input) -> `TeamService` (transaction) -> `TeamRepository` -> `MySQL`, then the answer comes back as a `TeamDto`.

Read the Team feature first (`TeamController`, `TeamService`, `TeamRepository`, `Team`, `frontend/src/api/teams.ts`). It is the pattern every other feature copies.

---

## 9. Team rules and documents

| Document | What it covers |
|---|---|
| [CONTRIBUTING.md](CONTRIBUTING.md) | Git workflow, branches, pull requests, Flyway migration rules |
| [docs/scenarios.md](docs/scenarios.md) | The 7 graded scenarios with expected results |
| [AGENTS.md](AGENTS.md) | Project rules read by AI coding tools |
| [docs/clickup.md](docs/clickup.md) | ClickUp structure and sprint tasks |
| [docs/frontend-components.md](docs/frontend-components.md) | Shared frontend helpers (`el`, dialog, toast...) with examples |

**Ownership**

| Area | Owner(s) |
|---|---|
| Backend core (auth, requests, rules) | _name_, _name_ |
| Algorithms (optimizer, FIFO, alternative dates) | _name_ |
| Frontend (pages, calendar, dashboards) | _name_, _name_ |
| Infra and quality (Docker, Flyway, CI, seed) | _name_ |

Rotate roles after week 2.

**Golden rules**
1. Never commit passwords, `.env` or real data.
2. Never edit a Flyway migration after it is merged.
3. Never use `innerHTML` with data coming from the API.
4. Every pull request: tests pass, one reviewer, and you can explain every line.
