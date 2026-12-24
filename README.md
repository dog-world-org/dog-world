# Dog World

A dog welfare website for India. One Spring Boot jar serves a React app and a REST API, backed by PostgreSQL.

Plan and progress: [docs/Plan.md](docs/Plan.md) and [docs/Phase1.md](docs/Phase1.md).

So far: accounts and sign-in, roles, the Emergency page, Legal help, Home vets, Grooming at home and the Questions page. The other Phase 1 pages are not built yet.

## Prerequisites

- JDK 25
- The latest Gradle, installed locally (there is no Gradle wrapper; the build refuses versions older than the one named in `build.gradle`). Below, `gradle` means `$GRADLE_HOME/bin/gradle`.
- Node.js 26, with npm
- PostgreSQL 18 or 19
- Docker, for `gradle :backend:integrationTest` and the database below

## Create the local database

With Docker. Port 5433 is used so it does not clash with another PostgreSQL on 5432:

```bash
docker run -d --name dogworld-postgres --restart unless-stopped -e POSTGRES_DB=dogworld -e POSTGRES_USER=dogworld -e POSTGRES_PASSWORD=dogworld -p 127.0.0.1:5433:5432 -v dogworld-pgdata:/var/lib/postgresql postgres:19
```

The password `dogworld` is for local development only.

## Start-up arguments

The app is told only where the database is and the key for secret settings. Everything else is read from the table `dog_world_properties`. There are no `.properties` or `.yml` settings files.

| VM argument | Or environment variable | What it is |
| --- | --- | --- |
| `-Ddogworld.db.url` | `DOGWORLD_DB_URL` | For example `jdbc:postgresql://localhost:5433/dogworld` |
| `-Ddogworld.db.user` | `DOGWORLD_DB_USER` | Database user |
| `-Ddogworld.db.password` | `DOGWORLD_DB_PASSWORD` | Database password |
| `-Ddogworld.master-key` | `DOGWORLD_MASTER_KEY` | 32 random bytes in base64. Encrypts and decrypts secret settings |

Make the master key once, and keep it somewhere safe and outside git. Without it the stored secrets cannot be read:

```bash
openssl rand -base64 32
```

VM arguments can be seen by other users of the computer (`ps`), so prefer environment variables for the password and the key, above all on a server.

## Build and test

```bash
gradle build
```

This runs the backend and frontend unit tests and the lint checks, and makes `backend/build/libs/dogworld-<version>.jar`. No database is needed.

To check start-up, the migrations and the database queries on a real PostgreSQL (needs Docker):

```bash
gradle :backend:integrationTest
```

## Run

To install and run it for a review on your own Ubuntu computer with one script, see [docs/Local.md](docs/Local.md) (`scripts/local.sh setup`). The steps below are the manual way.

```bash
export DOGWORLD_DB_URL=jdbc:postgresql://localhost:5433/dogworld DOGWORLD_DB_USER=dogworld DOGWORLD_DB_PASSWORD=dogworld DOGWORLD_MASTER_KEY='<your key>'
```

```bash
java -jar backend/build/libs/dogworld-0.1.0-SNAPSHOT.jar
```

Or with VM arguments:

```bash
java -Ddogworld.db.url=jdbc:postgresql://localhost:5433/dogworld -Ddogworld.db.user=dogworld -Ddogworld.db.password=dogworld -Ddogworld.master-key='<your key>' -jar backend/build/libs/dogworld-0.1.0-SNAPSHOT.jar
```

Open http://localhost:8080. The first start creates the tables, the settings and the token signing secret.

### End-to-end and accessibility checks

With the app running on port 8080, from `frontend/`:

```bash
E2E_EMAIL=<an account> E2E_PASSWORD=<its password> npm run e2e
```

They click through key flows (404 page, map pins, food checker, search, admin, Health Card) and run automatic WCAG 2.2 AA checks (axe) on the public pages in light and dark mode. Without `E2E_EMAIL` the signed-in tests are skipped. Set `PW_CHROMIUM` to use a Chromium that is already installed. They are not part of `gradle build`, because they need the app and its database.

For development with instant reload, run these in two terminals and open http://localhost:5173:

```bash
gradle :backend:bootRun
```

```bash
gradle :frontend:dev
```

`bootRun` needs no exported variables for the development database: it uses `jdbc:postgresql://localhost:5433/dogworld` (user and password `dogworld`) and reads the master key from `~/.dogworld/master-key`. Make that file once:

```bash
mkdir -p ~/.dogworld && (umask 077 && openssl rand -base64 32 > ~/.dogworld/master-key)
```

Exported `DOGWORLD_*` variables always win over these defaults.

## IntelliJ run configurations

The `.run/` folder holds ready-made run configurations, which IntelliJ IDEA shows in its run menu. Point IntelliJ at the local Gradle (Settings, Build Tools, Gradle: "Use Gradle from: local installation", Gradle JVM 25).

| Folder | Configuration | What it does |
| --- | --- | --- |
| Setup | Make dev master key | Creates `~/.dogworld/master-key` once; never overwrites it |
| Database | Start dev database | Starts (or first creates) PostgreSQL 19 in Docker on port 5433 |
| Database | Flyway info / migrate / validate | `gradle :db:flywayInfo`, `flywayMigrate`, `flywayValidate` on the development database |
| Build | Build all (backend + UI) | `gradle build`: compiles, unit tests and lint for backend and UI |
| Build | Build jar | `gradle :backend:bootJar`: the one runnable jar |
| Run | Run backend | `gradle :backend:bootRun` on http://localhost:8080 (the Debug button works too) |
| Run | Run UI | `gradle :frontend:dev` on http://localhost:5173, with `/api` sent to port 8080 |
| Run | Run backend + UI | Both of the above together |
| Checks | Unit tests (backend + UI) | Backend JUnit and UI Vitest tests |
| Checks | Integration tests (needs Docker) | `gradle :backend:integrationTest` against a real PostgreSQL |
| Checks | Lint UI / Format UI | ESLint and Prettier check / Prettier rewrite |
| Checks | Check for updates | `gradle dependencyUpdates :frontend:outdated` |

First time: Make dev master key, Start dev database, then Run backend + UI.

## Settings

Change settings with the jar itself (with the same start-up variables set), then restart the app. The value is asked for, so it does not end up in your shell history. Secrets are stored encrypted (AES-256-GCM).

```bash
java -jar backend/build/libs/dogworld-0.1.0-SNAPSHOT.jar settings list
```

```bash
java -jar backend/build/libs/dogworld-0.1.0-SNAPSHOT.jar settings set dogworld.public-url
```

Add `--encrypt` to encrypt a new setting; rows that already hold secrets are always encrypted. Each row of the table has a description.

For local development over plain http, set:

| Setting | Value |
| --- | --- |
| `dogworld.jwt.secure-cookie` | `false` |
| `dogworld.email.log-links` | `true` (verification and reset links appear in the log) |
| `dogworld.public-url` | `http://localhost:5173`, only with `gradle :frontend:dev` |

On a server keep the defaults and set `dogworld.public-url` to the site's address. `server.address` is `127.0.0.1`, so Caddy or Nginx in front must handle HTTPS.

## First OWNER account

Set `dogworld.bootstrap-owner-email` and `dogworld.bootstrap-owner-password` (10 characters or more), then start the app. The account is created only while there is no OWNER. Set the password setting to nothing afterwards and change the password on the My account page.

## Email

Email is off (`dogworld.email.enabled` is `false`) and nothing is sent. To turn it on, set `spring.mail.host`, `spring.mail.port`, `spring.mail.username`, `spring.mail.password` and `dogworld.email.from`, then `dogworld.email.enabled` to `true`. For ZeptoMail: host `smtp.zeptomail.in` (accounts in India) or `smtp.zeptomail.com`, port `587`, user `emailapikey`, password the send-mail token; check these in your ZeptoMail console.

## Emergency contacts

A contact is shown when someone has checked it, or when it names the source of its number (then it is marked "not yet checked"). Once you have called a number, mark it:

```sql
UPDATE place SET verified = true, verified_at = now(), verified_by = 'your name', verify_method = 'phone call'
 WHERE slug = 'cupa-rt-nagar' AND deleted_at IS NULL;
```

Remove one without deleting it: `UPDATE place SET deleted_at = now() WHERE slug = '...';`. Until the admin panel exists, add one with SQL:

```sql
INSERT INTO place (type, slug, name, status, city, area, phones, is_24x7, verified, verified_at, verified_by, verify_method)
VALUES ('HOSPITAL', 'example-hospital', 'Name of the hospital', 'PUBLISHED', 'Bengaluru', 'Area',
        '{"080 0000 0000"}', true, true, now(), 'your name', 'phone call');
```

`type` is one of HOSPITAL, CLINIC, RESCUE, AMBULANCE, SHELTER or HELPLINE. Opening hours, when not 24x7, go in `hours` as `{"mon": [["09:00", "21:00"]]}`.

## Database migrations

All tables and starting data are in one file, `db/src/main/resources/db/migration/V1__initial.sql`. A later change goes in a new file (`V2__<what>.sql`, and so on); a file that has run on a database is never edited. A development database made before 2026-12-15 (from the old 12 files) must be dropped and made again.

The app applies new migrations when it starts. By hand (the tasks use the development database on port 5433 unless `DOGWORLD_DB_URL`, `DOGWORLD_DB_USER` and `DOGWORLD_DB_PASSWORD` are set):

```bash
gradle :db:flywayInfo
```

Also `flywayMigrate`, `flywayValidate` and, only on a throwaway database, `flywayClean -Pdogworld.allowClean=true` (it deletes everything).

## Check for updates

```bash
gradle dependencyUpdates :frontend:outdated
```

## Credits

[Noto Sans](https://fonts.google.com/noto) font, SIL Open Font License.

## Legal help, home vets and grooming

Businesses and organisations come with the migration, all marked "not yet checked" with their source. People are never added without their agreement. To list a lawyer who asked to be listed (Bar Council Rule 36 forbids soliciting), record the date they agreed and their enrolment number; the database refuses a published lawyer without both:

```sql
INSERT INTO place (type, slug, name, status, city, phones, details)
VALUES ('LAWYER', 'a-lawyer', 'A. Lawyer', 'PUBLISHED', 'Bengaluru', '{"080 0000 0000"}',
        '{"enrolment_no": "KAR/0000/2000", "practice_area": "Animal law", "consent_given_at": "2026-12-15", "email": "lawyer@example.org"}');
```

A home vet or groomer who is one person (not a business) needs `"individual": "true"` and `consent_given_at` in `details` the same way (types `HOME_VET`, `GROOMER`). Prices go in `price_note` as a dated sentence. Once a lawyer has reviewed a FAQ answer, record it:

```sql
UPDATE article SET reviewer = '{"name": "A. Lawyer", "registration_no": "KAR/0000/2000"}', reviewed_at = current_date
 WHERE kind = 'LEGAL_FAQ' AND slug = 'feeding-spots' AND deleted_at IS NULL;
```

## FAQs

The Questions page (`/faq`) and Legal help read the `article` table (kinds `FAQ` and `LEGAL_FAQ`). A vet's review of a medical answer is recorded the same way as a lawyer's (the `reviewer` and `reviewed_at` columns), and then "vet review pending" goes away:

```sql
UPDATE article SET reviewer = '{"name": "Dr A. Vet", "registration_no": "KVC/0000"}', reviewed_at = current_date
 WHERE kind = 'FAQ' AND slug = 'dog-bite' AND deleted_at IS NULL;
```
