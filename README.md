# Dog World

A dog welfare website for India. One Spring Boot jar serves a React app and a REST API, backed by PostgreSQL.

Plan and progress: [docs/Plan.md](docs/Plan.md) and [docs/Phase1.md](docs/Phase1.md).

## Prerequisites

- JDK 25
- The latest Gradle, installed locally (there is no Gradle wrapper; the build refuses versions older than `minimumGradleVersion` in `gradle.properties`). Below, `gradle` means `$GRADLE_HOME/bin/gradle`.
- Node.js 24 or newer, with npm
- PostgreSQL 18 or 19
- Docker, for the database tests (they are skipped without it)

## Create the local database

With Docker. Port 5433 is used so it does not clash with another PostgreSQL on 5432:

```bash
docker run -d --name dogworld-postgres --restart unless-stopped -e POSTGRES_DB=dogworld -e POSTGRES_USER=dogworld -e POSTGRES_PASSWORD=dogworld -p 127.0.0.1:5433:5432 -v dogworld-pgdata:/var/lib/postgresql postgres:19
```

```bash
export DOGWORLD_DB_URL=jdbc:postgresql://localhost:5433/dogworld
```

Or with PostgreSQL installed on the computer (port 5432, no variable needed):

```bash
sudo -u postgres psql -c "CREATE ROLE dogworld LOGIN PASSWORD 'dogworld';"
```

```bash
sudo -u postgres psql -c "CREATE DATABASE dogworld OWNER dogworld;"
```

The password `dogworld` is for local development only.

## Environment variables

| Variable | Used for | Default in the `dev` profile |
| --- | --- | --- |
| `DOGWORLD_DB_URL` | Database address | `jdbc:postgresql://localhost:5432/dogworld` |
| `DOGWORLD_DB_USER` | Database user | `dogworld` |
| `DOGWORLD_DB_PASSWORD` | Database password | `dogworld` |
| `DOGWORLD_MEDIA_DIR` | Uploaded files (not used yet) | `media` |
| `DOGWORLD_BOOTSTRAP_OWNER_EMAIL`, `DOGWORLD_BOOTSTRAP_OWNER_PASSWORD` | First OWNER account, created at startup while there is none (password of 10 characters or more) | none |
| `DOGWORLD_JWT_SECRET` | Signs access tokens, at least 32 bytes (`openssl rand -base64 48`) | a random one at each start |

Outside the `dev` profile the three database variables and `DOGWORLD_JWT_SECRET` are required. Never commit secrets or `.env` files.

## Build and test

```bash
gradle build
```

This runs the backend and frontend tests and the lint checks, and makes `backend/build/libs/dogworld-<version>.jar`.

## Run

The jar, with the React app inside, on http://localhost:8080:

```bash
java -jar backend/build/libs/dogworld-0.1.0-SNAPSHOT.jar --spring.profiles.active=dev
```

For development with instant reload, run these in two terminals and open http://localhost:5173:

```bash
gradle :backend:bootRun
```

```bash
gradle :frontend:dev
```

## Sign in

There is no sign-in page yet; the API works. Start the app with the two bootstrap variables set, then:

```bash
curl -i -H 'Content-Type: application/json' -d '{"email":"you@example.org","password":"your-password","rememberMe":true}' http://localhost:8080/api/v1/auth/signin
```

The reply holds the access token (send it as `Authorization: Bearer <token>`) and sets the refresh cookie for `/api/v1/auth/refresh` and `/api/v1/auth/signout`.

## Database migrations

```bash
gradle :db:flywayInfo
```

Also `flywayMigrate`, `flywayValidate` and, only on a throwaway database, `flywayClean -Pdogworld.allowClean=true` (it deletes everything).

## Check for updates

```bash
gradle dependencyUpdates :frontend:outdated
```
