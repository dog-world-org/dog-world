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
11. Soft delete only: the app never removes a row. Deleting sets `deleted_at` and `deleted_by`; every table has both, and deleted rows are never shown.

## Session checklist

1. Read the two docs above.
2. Check for updates: `gradle dependencyUpdates` and `npm outdated` (in `frontend/`). Upgrade to latest stable one at a time, re-run tests. That includes Gradle itself: when a newer release is reported, install it, then raise `minimumGradle` in `build.gradle`.
3. Pick the next PENDING item in `docs/Phase1.md`.
4. Make the change, add or update tests, run `gradle build`, run the app if the change is user-facing.
5. Update DONE, PENDING, risks and the environment log in `docs/Phase1.md`.

## Build and run

- No Gradle wrapper. Use the local Gradle: `$GRADLE_HOME/bin/gradle` (or `gradle` on PATH), always the latest release. The build refuses anything older than `minimumGradle` in `build.gradle`.
- Build files are simple Groovy DSL (`build.gradle`, `settings.gradle`). No Kotlin DSL, `buildSrc` or convention plugins.
- `gradle build`: builds and tests db, backend and frontend (no Docker needed).
- `gradle :backend:integrationTest`: start-up, migrations and database queries against PostgreSQL in Docker.
- `gradle :backend:bootRun`: runs the app on http://localhost:8080. Without exported start-up variables it uses the development database on port 5433 and the master key in `~/.dogworld/master-key` (README).
- `gradle :frontend:dev`: Vite dev server with `/api` proxied to port 8080.
- `gradle :backend:bootJar`: one jar at `backend/build/libs/dogworld-<version>.jar` (includes the frontend).
- `gradle :db:flywayMigrate` / `flywayInfo` / `flywayValidate`: database migrations.
- **No `.properties` or `.yml` settings files.** Every setting is a row in `dog_world_properties`, read before Spring Boot starts (`org.dogworld.config`). A new setting means a new migration that adds its row. The app is given only the database address, user, password and the master key. Never commit secrets or `.env` files.

## Layout

- `db/`: Flyway SQL migrations (`src/main/resources/db/migration`, `V<n>__<name>.sql`). Everything up to 2026-12-15 is in `V1__initial.sql`. Never edit an applied migration; add a new one (V2, V3 ...).
- `.run/`: IntelliJ run configurations (build, run backend, UI or both, Flyway, tests, updates). Keep them in step with the Gradle tasks.
- `backend/`: Spring Boot, package `org.dogworld` (note: `in` is a reserved word in Java, so `in.dogworld` cannot be used), one package per module (`config`, `accounts`, `knowledge`, `directory`, `streetdogs`, `support`, `shop`, `healthcard`, `admin`, `shared`). Modules talk through public service classes only (Spring Modulith verifies this).
- `frontend/`: React + TypeScript + Vite. All UI text goes through i18n files.
- `docs/`: Plan.md and Phase1.md.

## Coding conventions

- Soft delete: an entity extends `shared.SoftDeletable` and has `@SQLRestriction("deleted_at is null")` and `@SQLDelete`. Never write `delete from`: update `deletedAt`. Native queries must add `deleted_at is null` themselves. Unique indexes are partial (`where deleted_at is null`).
- When rows that belong to a user are marked deleted in the same transaction as the user, do the user's rows first.
- Plain controllers, services and repositories. Short methods, clear names, no clever abstractions.
- API under `/api/v1`, JSON, paginated lists, validated input, consistent error format.
- Access checks happen in the backend (central `AccessPolicy`); the frontend only hides controls.
- OWNER/ADMIN rules: ADMIN can never delete, disable or modify an OWNER or grant OWNER; the last active OWNER is protected. Test every path.
- Money is integer paise (later phases). Times are stored in UTC, shown in Asia/Kolkata.
- Never log passwords, tokens, or personal data (including adopter and fosterer details in `dog.placements` and Health Card data).
- Medical content needs a named vet reviewer and review date before publishing. Feeding spots must come from an approving local body (GBA in Bengaluru).

## Testing

- Each test names the behaviour it proves, for example `userGets403OnAdminAddresses` or `reusedRefreshTokenRevokesWholeFamily`.
- Assert real outcomes (HTTP status and body, what was saved or deleted, cookie attributes, token claims, what the person sees), not only "no exception".
- Cover failure cases, edge cases and security rules, not only the happy path.
- Unit tests use JUnit 5 and Mockito and no real database, storage, file system, email or network: mock repositories, media storage, the email sender and the `Clock`. Use real collaborators for our own logic; never mock the thing being tested.
- Controller and security tests use `@WebMvcTest` with the real `SecurityFilterChain` and `@MockitoBean` for repositories and external services.
- Frontend tests use Vitest and Testing Library with a fake `fetch`.
- Never weaken an assertion, skip a test or change production behaviour just to make a test pass. No coverage-only tests.
- A bug fix starts with a failing test that reproduces it.
- `gradle :backend:integrationTest` holds the only tests that need Docker (tag `integration`): the app starts from a real PostgreSQL, the migrations run and the hand-written queries are checked. `gradle build` does not run it. Run it after changing a migration, an entity or a repository query.

## Safety

- Do not commit, push or deploy unless Rishi asks.
- Do not run destructive database commands (`flywayClean`, `DROP`) on anything except a throwaway dev database, and only with Rishi's go-ahead.
- Ask before installing system packages.
