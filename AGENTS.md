# AGENTS.md

Instructions for AI coding agents (Claude Code and others) working on Dog World.

## What this is

Dog World is a dog welfare website for India, built as sewa (service), launching in Bengaluru. One Spring Boot jar serves a React app and a REST API, backed by PostgreSQL.

## Read first, every session

1. `docs/Plan.md`: overall plan, project rules (section 0), decisions log, architecture.
2. `docs/Phase1.md`: current phase details and tracker (DONE, PENDING, assumptions, risks, environment log).

These two files are the source of truth. If code and docs disagree, ask Rishi, then fix whichever is wrong. Record every new decision in Plan.md section 5.

## Project rules (from Rishi)

1. Dog welfare is the highest priority.
2. Be as helpful and accurate as possible for feeders, rescuers, fosterers and pet parents.
3. Keep all versions, dependencies and artifacts on the latest stable releases.
4. User security is critical.
5. System stability and security are critical.
6. Write simple, human-readable code. Simplicity first.
7. Avoid heavy normalisation. Keep tables, sequences and views few; prefer a `type` column and JSONB for small nested lists.
8. After each code or config change, write or update unit tests and run the app where possible.
9. Targets: Rishi's local Ubuntu machine and later a managed Ubuntu VPS.
10. Focus on performance and efficient code.

## Session checklist

1. Read the two docs above.
2. Check for updates: `gradle dependencyUpdates` and `npm outdated` (in `frontend/`). Upgrade to latest stable one at a time, re-run tests. That includes Gradle itself: when a newer release is reported, install it, then raise `minimumGradleVersion` in `gradle.properties`.
3. Pick the next PENDING item in `docs/Phase1.md`.
4. Make the change, add or update tests, run `gradle build`, run the app if the change is user-facing.
5. Update DONE, PENDING, risks and the environment log in `docs/Phase1.md`.

## Build and run

- No Gradle wrapper. Use the local Gradle: `$GRADLE_HOME/bin/gradle` (or `gradle` on PATH), always the latest release. The build refuses anything older than `minimumGradleVersion`.
- Build files are simple Groovy DSL (`build.gradle`, `settings.gradle`). No Kotlin DSL, `buildSrc` or convention plugins.
- `gradle build`: builds and tests db, backend and frontend.
- `gradle :backend:bootRun`: runs the app with the dev profile on http://localhost:8080.
- `gradle :frontend:dev`: Vite dev server with `/api` proxied to port 8080.
- `gradle :backend:bootJar`: one jar at `backend/build/libs/dogworld-<version>.jar` (includes the frontend).
- `gradle :db:flywayMigrate` / `flywayInfo` / `flywayValidate`: database migrations.
- Config comes from environment variables (see `docs/Phase1.md` section 5). Never commit secrets or `.env` files.

## Layout

- `db/`: Flyway SQL migrations (`src/main/resources/db/migration`, `V<n>__<name>.sql`). Never edit an applied migration; add a new one.
- `backend/`: Spring Boot, package `org.dogworld` (note: `in` is a reserved word in Java, so `in.dogworld` cannot be used), one package per module (`accounts`, `knowledge`, `directory`, `streetdogs`, `support`, `shop`, `healthcard`, `admin`, `shared`). Modules talk through public service classes only (Spring Modulith verifies this).
- `frontend/`: React + TypeScript + Vite. All UI text goes through i18n files.
- `docs/`: Plan.md and Phase1.md.

## Coding conventions

- Plain controllers, services and repositories. Short methods, clear names, no clever abstractions.
- API under `/api/v1`, JSON, paginated lists, validated input, consistent error format.
- Access checks happen in the backend (central `AccessPolicy`); the frontend only hides controls.
- OWNER/ADMIN rules: ADMIN can never delete, disable or modify an OWNER or grant OWNER; the last active OWNER is protected. Test every path.
- Money is integer paise (later phases). Times are stored in UTC, shown in Asia/Kolkata.
- Never log passwords, tokens, or personal data (including adopter and fosterer details in `dog.placements` and Health Card data).
- Medical content needs a named vet reviewer and review date before publishing. Feeding spots must come from an approving local body (GBA in Bengaluru).

## Safety

- Do not commit, push or deploy unless Rishi asks.
- Do not run destructive database commands (`flywayClean`, `DROP`) on anything except a throwaway dev database, and only with Rishi's go-ahead.
- Ask before installing system packages.
