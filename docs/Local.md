# Running Dog World on your own computer

For testing and reviewing Phase 1 on Rishi's Kubuntu machine before any server is bought. One script does everything: `scripts/local.sh`.

## What it uses

- Its own PostgreSQL 19 container, `dogworld-review-db`, on `127.0.0.1:5434` (data in the Docker volume `dogworld-review-pgdata`). The development database on 5433 and any other PostgreSQL (for example on 5432) are left alone.
- `~/.dogworld/master-key`: the key for secret settings. Made once if missing, never overwritten. If `gradle :backend:bootRun` already made it, the same key is used.
- `~/.dogworld/review/`: the database password (`db-password`, random, made once), the running copy of the jar, the log (`app.log`), uploaded photos (`media/`) and the built version (`version`).
- The app on http://localhost:8080, reachable only from this computer.

## Before the first run

You need JDK 25, the latest Gradle (`GRADLE_HOME` set), Node.js 26, Docker (with your user in the `docker` group), git, curl and openssl. The script checks them and says what is missing.

Use a clean checkout of `main`, for example:

```bash
git clone https://github.com/dog-world-org/dog-world.git ~/GIT/dog-world-review
cd ~/GIT/dog-world-review
```

## Commands

| Command | What it does |
| --- | --- |
| `scripts/local.sh setup` | First time: checks the tools, makes the key and the database, builds and tests (`gradle build`), sets the review settings, asks for your OWNER email and password, starts the app |
| `scripts/local.sh start` | Starts the database (if stopped) and the app, and waits until it answers |
| `scripts/local.sh stop` | Stops the app (the database keeps running; it is small) |
| `scripts/local.sh restart` | Stop, then start (needed after changing a setting) |
| `scripts/local.sh status` | Running or not, built version, database state |
| `scripts/local.sh logs` | Follows the log; Ctrl+C to leave |
| `scripts/local.sh owner` | Makes the first OWNER account if setup skipped it: asks for your email and a password (10 or more characters, not shown), restarts, then empties the stored password |
| `scripts/local.sh update` | Pulls the latest `main`, builds and tests it, then restarts on it. A failed build leaves the running app as it was. New migrations run as the app starts |

`setup` can be run again safely: it keeps the key, the password, the database and its data, and an existing OWNER.

## Review settings it sets

| Setting | Value | Why |
| --- | --- | --- |
| `dogworld.jwt.secure-cookie` | `false` | Plain http on localhost |
| `dogworld.email.log-links` | `true` | Email is off; verification and reset links appear in the log instead |
| `dogworld.content.preview-in-review` | `true` | Shows the first aid guides that still wait for a vet. A live site keeps this `false` |
| `dogworld.media-dir` | `~/.dogworld/review/media` | Where Health Card and breed photos go |
| `dogworld.public-url` | `http://localhost:8080` | Used in emailed links |

The OWNER password setting is emptied again once the account exists. Change other settings with the jar, then `restart`:

```bash
export DOGWORLD_DB_URL=jdbc:postgresql://localhost:5434/dogworld DOGWORLD_DB_USER=dogworld
export DOGWORLD_DB_PASSWORD="$(cat ~/.dogworld/review/db-password)" DOGWORLD_MASTER_KEY="$(cat ~/.dogworld/master-key)"
java -jar ~/.dogworld/review/dogworld.jar settings list
```

## Opening it from a phone on the same Wi-Fi

The app listens on this computer only (`server.address` is `127.0.0.1`). For the phone checks below, the simplest way is a USB cable and Chrome's port forwarding (Android: `chrome://inspect`, "Port forwarding", 8080 to localhost:8080), so the phone opens http://localhost:8080 as if it were the computer. Nothing on the computer needs to change.

## Starting over with an empty database

Only if you want to throw away everything entered during the review (accounts, dogs, edits). It cannot be undone:

```bash
scripts/local.sh stop
docker rm -f dogworld-review-db && docker volume rm dogworld-review-pgdata
scripts/local.sh setup
```

## Review checklist

Work through it signed out first, then signed in as OWNER, on the computer and on a phone.

1. **Home**: the "I'm here as a" hubs, search, the Emergency card. Does each kind of user find their things quickly?
2. **Emergency**: contacts, call and WhatsApp buttons, the night card after 9 pm.
3. **First aid**: list and a guide (red flags, steps, don'ts). Marked as waiting for a vet.
4. **Is it safe?**: a few foods (grapes, chocolate, rice, onion).
5. **Breeds**: filters, an Indian breed page and its tabs.
6. **Find a vet / Directory**: list, filters, "nearest first", **the map with its tiles** (PENDING 27: not checked in the cloud), a directory entry, "something wrong? tell us".
7. **Street dogs**: law and feeder guide, feeding spots (empty for now, with 1533).
8. **Support, Shop, Legal help, Questions, Home vets, Grooming**.
9. **Sign up** a second account (the verification link is in `scripts/local.sh logs`), sign in, remember me, sign out.
10. **Health Card**: add a dog, a vaccine with a next due date, a phone photo; the due-soon list; the printable card (browser print to PDF).
11. **My account**: Saved list, download my data, signed-in devices; delete the second account.
12. **Admin**: mark a contact checked, edit a place, record a vet review, publish and hide, the suggestions queue, users and roles (an ADMIN cannot touch an OWNER).
13. **Offline**: on the phone, open Emergency once, turn on flight mode, open Emergency and a first aid guide again.
14. **Not checkable in the cloud (PENDING 18)**: listen to a few pages with TalkBack (Android) or VoiceOver (iPhone); how fast pages open on a mid-range phone (over the USB link this tests the phone, not the mobile network, which waits for the server); map tiles loading in a normal browser.

Note what feels wrong or slow as you go; small fixes come after the review.
