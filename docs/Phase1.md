# Dog World: Phase 1 implementation plan and tracker

> **Source of truth for Phase 1.** Read `Plan.md` first for the overall plan, including the project rules in its section 0. Update the DONE and PENDING lists, assumptions and risks in this file as work happens.

**Every work session:** (1) read Plan.md and this file; (2) check for dependency updates (`gradle dependencyUpdates`, `npm outdated` in `frontend/`) and upgrade to latest stable, then re-run tests; (3) after each code or config change, add or update unit tests and run the app where possible; (4) update DONE, PENDING, risks and the environment log here.

- Last updated: 2026-12-15
- Target: Phase 1 working fully on Rishi's machine in about 10 days. Deployment and domain come later.
- Phase 1 handles **no money**. No legal entity needed.

## Where we are (2026-12-24)

**Built this pass (server and UI in parallel, Rishi's request of 2026-12-24):** every Phase 1 table and API, and every Phase 1 screen reads from the server. Migration V2 adds food_item, breed, dog, shop_link, suggestion, content_revision, media_file and site_setting, extends article and place, adds PostgreSQL full-text search (generated `search_vector` columns with GIN indexes) and the new settings. V3 (content thread) seeds 10 first aid guides, 59 foods, 27 breeds and the street dog law guide. New APIs: first aid, foods, breeds, directory (filters, nearest first), feeding spots, NGOs, shop links, street dog guide, search, public settings, Health Card (`/api/v1/me/dogs`), saved items, suggestions, download my data, delete my account, and the admin API (dashboard, places with "mark checked", articles, foods, breeds, shop links, publish and revisions, suggestions queue, site settings, technical settings read-only). The UI adds a not-found page, an error boundary, "something wrong? tell us" on listings and guides, Your data (download, delete) on My account, the home page notice, and empty, loading and failed states on every list.

**Bugs fixed (audit of 2026-12-24):** the map works in the jar (the security policy allows the tile server from `dogworld.map.tile-url`; markers use the `dw-pin` CSS class instead of a blocked inline style); unknown addresses show a 404 page with Emergency first; `settings set --help` prints help and saves nothing (unknown names are refused); the directory reads the database. Still open: the signed-out 401 in the browser console, and the dependency updates (PENDING 28).

**Checked (2026-12-24, in the cloud):** `gradle build` (all backend unit tests, ModularityTest, 167 frontend tests, lint) passes; `gradle :backend:integrationTest` (37 tests on PostgreSQL 19 with V1 to V3) passes. A fresh database was migrated with `flywayMigrate` (V1, V2, V3), the jar was started on it with `dogworld.content.preview-in-review=true`, and a Playwright run in Chromium went through home, first aid, a guide, Is it safe?, a breed, the directory list and map (25 pins drawn; tiles are blocked by the cloud network, not by the app), the street dog guide, feeding spots (empty state), search, two 404s, sign-in as the first OWNER, admin "mark checked" (unchecked count went down by one), publishing a first aid guide without a vet (refused with the right message), adding a dog to the Health Card, and reporting a problem on a listing (reached the admin queue).

**Built after Rishi's decision walkthrough (2026-12-24, all pushed to main):**
- Vet review: a vet reads a shared document; an admin then enters the vet's name, registration number and review date (admin panel and `PUT /api/v1/admin/{articles,foods,breeds}/{id}/review`; a future date is refused).
- Admin add and edit forms for places (including feeding spots and exact map positions), first aid guides, foods and breeds, one form editor for all; publish or hide per place.
- Support page lists rescue groups with their phone and website, marked "not yet checked"; feeding spots keep "list coming" with 1533 and the feeder's rights.
- Save buttons on first aid guides, foods, breeds and places; Saved list on My account.
- Health Card photos (V4): JPEG or PNG, made smaller (1600 px) in the browser and again on the server, saved as a fresh JPEG so EXIF and GPS data are gone; only the owner can add, see or remove them. A replaced or removed photo's row is marked deleted and its file removed from disk.
- Works offline: the site can be added to the home screen; after one visit Emergency contacts and the first aid guides on the public list (vet-reviewed only) open with no signal. Nothing personal is kept offline.
- Shop links form and breed photos with permission records in the admin panel.
- Checked in the cloud: `gradle build`, `gradle :backend:integrationTest` (37 tests, V1 to V4) and the Playwright run against the jar (43 tests, including adding a shop link and a breed photo: key flows, admin forms, saving, a phone-style photo upload with GPS data, offline Emergency and first aid, axe in light and dark) all pass.

**Not checked:** real email sending, page speed, screen readers, map tiles in a real browser on Rishi's network.

**Waiting on Rishi:**
- Vet reviewers for the 10 first aid guides; they stay hidden on a live site until a vet is named (PENDING 16).
- Call and check the emergency contacts (PENDING 20), now possible from the admin panel's Places section.
- Donation links for the NGOs (the Support page lists rescue groups with contacts meanwhile, PENDING 29).
- Ask partner NGOs for breed photos with written permission; add them in the admin panel (PENDING 32).
- Register for ZeptoMail when ready (PENDING 21).

### Earlier status (2026-12-15)


**Working:** soft delete everywhere; 32 Bengaluru emergency contacts (none checked yet); sign-up, sign-in with "remember me", email verification and password reset (email itself is off), My account with signed-in devices, sign out; roles and the user management API; all settings in the database with encrypted secrets; the Emergency page and API; Legal help, Home vets and Grooming at home pages, and a Questions page with 17 FAQs on rescue, sterilisation, feeding and neighbours (all found on the web or written from sources, none checked by Rishi, a lawyer or a vet yet); colours, Noto Sans and dark mode.

**Checked (2026-12-15, in the cloud):** `gradle build` (backend and frontend unit tests) and the PostgreSQL 19 checks in `integrationTest` pass with the single migration. The old 12 migrations and the new one were applied to two empty databases and compared: same tables, columns, constraints, indexes and visible rows, except the 2 unused columns that were dropped on purpose. Every `.run` configuration was run, and the app was started with "Run backend + UI".

**UI built, waiting for Rishi's sign-off (2026-12-15):** every Phase 1 screen exists in the web app: home with "I'm here as a" hubs (pet parent, rescuer, feeder, fosterer, activist), first aid list and guide, Is it safe?, breeds and breed page, directory with list, map, filters and "nearest first", directory entry, law and feeder guide, feeding spots, support an NGO, shop, search, Health Card (my dogs, dog page, printable card), admin panel (overview, places, content, suggestions, users and roles, settings), about, contact, grievance, terms and disclaimer. The shell has a header with an Explore menu, a phone bottom bar (Home, First aid, Find a vet, Health Card, More) and a footer. Pages without an API read sample data from `frontend/src/data/` and show a "Sample content" note; each data file names the API that replaces it. The directory uses the real V1 contacts; first aid, food, breed and street dog texts are written from common guidance and wait for a vet or lawyer.

**Not started (server side):** APIs and tables for first aid, foods, breeds, directory, feeding spots, NGOs, shop, search, Health Card and admin; media upload; offline use.

**Not checked:** real email sending, page speed, screen readers, the look of the sign-in and account pages in the new colours.

**Waiting on Rishi:**
- Call and check the emergency contacts (PENDING 20).
- Register for ZeptoMail when ready (PENDING 21).
- Vet reviewers and launch content (PENDING 16).
- A lawyer to review the legal FAQ, and any lawyers who agree to be listed (PENDING 24).
- Check the home vet and grooming businesses, and send details of Pet Fit India (PENDING 25).

---

## 1. Scope

**In:**
1. Accounts: email + password (with email verification), JWT access and refresh tokens, password reset, RBAC (OWNER, ADMIN, USER), saved items, suggestions, download my data, delete account.
2. Emergency page: Bengaluru 24x7 hospitals (open now, nearest first), rescue and ambulance contacts, helplines, after-hours card, top 5 urgent first aid guides. Works offline after one visit.
3. First aid knowledge base: symptom search, guides by situation, article page with red flags, steps, don'ts, reviewer and review date.
4. Toxic food checker ("Is it safe?"): Safe, Caution, Toxic with reasons and symptoms.
5. Breeds knowledge base with filters; breed page tabs: Overview, Health, Food, Care, Living in India. Indian breeds first.
6. Directory: hospitals, clinics, rescue groups, ambulances, shelters, helplines; map and list; open now and 24x7 filters; report wrong info.
7. Street dogs: law and feeder guide; feeding spots approved by GBA (local body elsewhere) on a map, by ward.
8. Support an NGO: verified partners, buttons to their own donation pages or UPI. Notice: Dog World handles no money.
9. Shop: curated affiliate links with disclosure.
10. Search across first aid, foods, breeds and directory.
11. Legal pages: terms, privacy notice, grievance officer (Rishi), medical disclaimer, about, contact.
12. Health Card (formerly "pet passport"): a signed-in user adds their dogs; each dog has photo, breed, sex, birth date (or approximate), sterilised, microchip number, vaccinations (name, date given, next due, vet), deworming and tick or flea treatments (date, product, next due), allergies (linked to the food checker), conditions, medicines, weight log, regular vet and emergency contact. A "due soon" list on My account and the home page (no email needed). A printable one-page card (browser print to PDF) to carry to the vet or when travelling. Private to the owner by default.
13. Legal help (added 2026-12-15): a FAQ in plain language with sources and review dates, free legal aid contacts, and a lawyer list that stays empty until a lawyer asks to be listed.
14. Home services (added 2026-12-15): home vets and vaccination at home, and home grooming. Neutral A to Z lists of businesses, not rated or ranked.
15. Questions page (added 2026-12-15): 17 short FAQs grouped as Rescue, Sterilisation (ABC), Feeding, Neighbours and societies; each with sources, date checked, review state; medical ones show "Vet review pending".
16. Admin panel: dashboard, content editors, suggestion queue, users and roles, site settings, revisions.

**Out (later phases):** Health Card email or WhatsApp reminders, adoption, foster, lost and found, cruelty reports, donation cases, blood donors, volunteers, Hindi, phone OTP, payments, relocation, live dispatch, two-step verification, audit log, Google sign-in (later, optional).

## 2. Pages and routes

Every page shares the header (logo, menu, search, red Emergency button, sign in) and footer (about, contact, grievance officer, terms, privacy, disclaimer). Mobile bottom bar: Home, First aid, Find a vet, Health Card, More (decision 2026-12-15).

| Page | Route | Contents (top to bottom) |
| --- | --- | --- |
| Home | `/` | Emergency card ("Call a 24x7 vet", "First aid now"); search; tiles (First aid, Breeds, Find a vet, Feeding spots); quick food checker; featured Indian breed; partner NGOs strip; mission and how to help |
| Emergency | `/emergency` | City picker (Bengaluru default, remembered); open-now hospitals with call, WhatsApp, directions; rescue and ambulance contacts; helplines; after-hours card; top 5 first aid guides (poisoning, road accident, heatstroke, bleeding, choking) |
| First aid home | `/first-aid` | Symptom search; "go to a vet now if" list; topics by situation; disclaimer banner |
| First aid article | `/first-aid/:slug` | Red-flag box; steps; what not to do; when it can wait; illustration or video; related; reviewed by (vet name, registration number); review date; sources; sticky call bar on mobile |
| Food checker | `/is-it-safe` | Search; verdict with why, symptoms, link to poisoning guide; A to Z list |
| Breeds | `/breeds` | Filters (size, energy, coat, apartment, heat, Indian); cards |
| Breed page | `/breeds/:slug` | Hero; quick facts; tabs Overview, Health, Food, Care, Living in India; adopt-don't-shop note; sources |
| Directory | `/directory` | Map/list toggle; filters (type, open now, 24x7, area); cards with verified badge, hours, call, WhatsApp, directions, last verified, report wrong info |
| Directory entry | `/directory/:slug` | Details, services, hours by day, photos, map, verified by and when, suggest an edit |
| Legal help | `/legal-help` | Notice "General information, not legal advice"; link to Emergency; 10 FAQ answers (each with sources, date checked, "reviewed by a lawyer: pending"); free legal aid organisations (NALSA 15100, Karnataka State Legal Services Authority, FIAPO, CUPA); lawyers (empty until consent) |
| Questions | `/faq` | Notice (not legal or medical advice); link to Legal help; 17 FAQs under four topic headings; each opens to a plain answer, date checked, "Reviewed by a lawyer: pending", "Vet review pending" where medical, and sources |
| Home vets | `/home-vet` | Notice "Dog World does not vouch for these providers" and "Ask to see the vet's registration"; A to Z list with dated price notes, areas, call or WhatsApp, "not yet checked" label with source |
| Grooming at home | `/grooming` | Same notice and list for home groomers |
| Street dog guide | `/street-dogs` | Feeder rights and duties; RWA duties (ABC Rules 2023); Supreme Court orders explained; reporting cruelty (BNS s.325, police complaint steps); helplines; sources |
| Feeding spots | `/street-dogs/feeding-spots` | Map and list of approved spots by ward, with approving body, source and date |
| Support an NGO | `/support` | Partner NGOs, what they do, area, donation page or UPI buttons; no-money notice; Indian donors only unless NGO is FCRA-registered |
| Shop | `/shop` | Categories; product cards linking to partner stores; affiliate disclosure |
| Search | `/search?q=` | Results grouped by type |
| Auth | `/signup`, `/signin`, `/verify-email`, `/reset` | Email and password; 18+ confirmation; privacy notice |
| Health Card | `/account/dogs`, `/account/dogs/:id`, `/account/dogs/:id/card` | List of my dogs with due-soon badges; dog page with tabs Overview, Vaccines, Deworming and parasites, Health (allergies, conditions, medicines), Weight, Vet; printable card view |
| My account | `/account` | Profile; saved items; my suggestions; security (password, sign out everywhere); download my data; delete account |
| Static | `/about`, `/contact`, `/terms`, `/privacy`, `/grievance`, `/disclaimer` | As named |
| Admin | `/admin/*` | Dashboard; editors (articles, foods, breeds, directory, feeding spots, NGOs, shop links, vet reviewers, cities); suggestions; users and roles; settings |

## 3. Roles and access rules

| Action | OWNER | ADMIN | USER |
| --- | --- | --- | --- |
| Read public pages | Yes | Yes | Yes (also logged out) |
| Own profile, password, delete own account | Yes | Yes | Yes |
| Save items, suggest corrections | Yes | Yes | Yes (email verified) |
| Manage own dogs' Health Cards | Yes | Yes | Yes (own dogs only) |
| View another user's Health Card | No (private) | No (private) | No |
| Create, edit, publish content | Yes | Yes | No |
| Review suggestions | Yes | Yes | No |
| View users | Yes | Yes, but not an OWNER's email | No |
| Disable, enable, delete a USER | Yes | Yes | No |
| Disable, enable, delete an ADMIN | Yes | No | No |
| Change roles (including making an OWNER) | Yes | No | No |
| Disable, delete or demote another OWNER | No | No | No |
| Step down from OWNER | Yes, while another active OWNER remains | - | - |
| Site settings | Yes | Yes | No |

Enforcement:
- Checks live in the backend (method security + a central `AccessPolicy` service); the frontend only hides controls.
- Unit tests must cover every row, especially "ADMIN cannot touch OWNER" and "last OWNER is protected".
- First OWNER is created at startup, only while no OWNER exists, from the settings `dogworld.bootstrap-owner-email` and `dogworld.bootstrap-owner-password` (at least 10 characters, stored encrypted). The password is never logged. Change it after first sign-in.
- Medical articles can only be published with a vet reviewer and review date set.

Sign-in details:
- Passwords at least 10 characters and at most 128, hashed with Argon2id (Spring Security `Argon2PasswordEncoder`). Weak ones are recognised by pattern (`PasswordRules`), after reading 0, 1, 3, 4, 5, @ and $ as letters: up to three common words with numbers or symbols; keyboard and alphabet runs; a short block repeated; no letters at all (number runs, phone numbers, dates); or containing the person's name or the part of their email before "@". The rules are in code, not settings, so each has a test. No password list is downloaded.
- Email verification link valid 24 hours; reset link valid 30 minutes; single-use tokens stored hashed.
- Wrong passwords: after 3 for the same email from the same address, each further one doubles the wait (1 second up to 15 minutes). 20 wrong passwords from one address lock that address for 15 minutes. Accounts are never locked. Auth endpoints are also rate limited. All numbers are settings.
- Access token: JWT signed with HS256 (setting `dogworld.jwt.secret`, at least 32 bytes, made on the first start), 15 minutes, claims `iss` (dogworld), `sub` (user id), `email`, `role`, `tv` (token version), `sid` (sign-in id), `iat`, `exp`. The frontend keeps it in memory only (never localStorage) and sends `Authorization: Bearer`. The `role` claim becomes `ROLE_<role>`.
- Refresh token: random 256 bits; only its SHA-256 hash is stored (`user_token`, purpose REFRESH). Sent as cookie `dogworld_refresh`: HttpOnly, SameSite=Strict, Secure (except dev), path `/api/v1/auth`. Lasts 30 days with "remember me", otherwise 1 day and until the browser closes. Each use replaces it; using an old one again ends the whole family. The frontend must run only one refresh at a time.
- Sign out marks the current family deleted. Sign out everywhere marks all of them and raises `app_user.token_version`. A password reset does the same; a password change keeps the current sign-in and ends the others. Disabling or deleting a user, or changing a role, ends their sign-ins too.
- A sign-in ends after 90 days even with "remember me". The account page lists signed-in devices (browser type and shortened IP address) and can end each one.
- Every request with an access token checks in the database that its sign-in is still active (claim `sid`), the user is ACTIVE and `tv` matches, so revocation is immediate everywhere. The role comes from the token, so a role change must raise `token_version`.
- Google sign-in: later, optional. If added it must issue the same pair of tokens.
- Two-step verification (TOTP) is deferred to Phase 2 (decision 2026-12-13). Until then, OWNER and ADMIN accounts rely on strong passwords and sign-in delays.
- No server sessions (`STATELESS`). CSRF protection is off: API calls use the Bearer header, and the cookie endpoints rely on SameSite=Strict plus an `Origin` header check.
- Email sending: SMTP through Spring Mail, off while `dogworld.email.enabled` is `false`. A developer can have links logged instead with `dogworld.email.log-links`.

### Removing or deactivating an OWNER (database only)

No screen or API can do this. It needs a special technical request, and someone with database access runs it. Nothing is removed. Do the tokens first:

```sql
BEGIN;
UPDATE user_token SET deleted_at = now()
 WHERE user_id = (SELECT id FROM app_user WHERE email = 'owner@example.org' AND deleted_at IS NULL) AND deleted_at IS NULL;
UPDATE app_user SET status = 'DELETED', deleted_at = now(), token_version = token_version + 1
 WHERE email = 'owner@example.org' AND deleted_at IS NULL;
COMMIT;
```

To deactivate instead (can be undone), set `status = 'DISABLED'`, leave `deleted_at` empty, and keep the `token_version` change. If no OWNER is left, the next start creates one from the bootstrap settings when they are filled in, so empty them unless that is wanted.

## 4. Data model (Phase 1)

**Soft delete:** every table has `deleted_at` and `deleted_by` (empty when the app itself did it, for example an expired token). Deleted rows are kept, never read, and left out of unique indexes, so a deleted email or short name can be used again. A nightly job marks expired tokens.

Project rule 7: keep tables few. Similar things share one table with a `type` column; small nested lists are JSONB columns. Phase 1 has **13 tables** (plus Flyway's history table). IDs are `bigint generated always as identity`.

Content tables also have `status` (DRAFT, IN_REVIEW, PUBLISHED, ARCHIVED), `created_at`, `updated_at`, `created_by`, `updated_by`.

| # | Table | Key fields |
| --- | --- | --- |
| 1 | `app_user` | email (citext, unique), password_hash, display_name, role (OWNER, ADMIN, USER), status (ACTIVE, DISABLED, DELETED), token_version, email_verified_at, saved_items (JSONB list of {type, id}), adult_confirmed_at, privacy_notice_version, privacy_accepted_at, last_login_at, failed_logins, locked_until |
| 2 | `user_token` | user_id, purpose (VERIFY_EMAIL, RESET_PASSWORD, REFRESH), token_hash, expires_at, used_at; REFRESH only: family_id, remember_me, user_agent, ip (shortened), session_started_at. Expired rows are marked deleted nightly. |
| 3 | `article` | slug, kind (FIRST_AID, LAW_GUIDE, GENERAL, LEGAL_FAQ, FAQ), topic (RESCUE, STERILISATION, FEEDING, NEIGHBOURS; general FAQs only), needs_vet (medical: shows "vet review pending"), title, summary, situation, red_flags (JSONB list), body_md, position, reviewer (JSONB: name, registration_no, council; empty until signed off), reviewed_at, last_reviewed (when we last compared it with its sources), sources (JSONB list of {url, title, date}), locale, search_vector. Created in V8 with the columns the legal FAQ needs; the rest are added when first aid is built. FIRST_AID cannot be PUBLISHED without a reviewer and date (database check). |
| 4 | `food_item` | name, aliases (text[]), verdict (SAFE, CAUTION, TOXIC), why, symptoms, article_id, search_vector |
| 5 | `breed` | slug, name, is_indian, size, weight_kg (JSONB min/max), lifespan_years (JSONB min/max), energy, coat, climate_fit, apartment_fit, tabs (JSONB: overview, health, food, care, india as Markdown), health_items (JSONB list of {kind: PRONE_DISEASE/ALLERGY/RISKY_FOOD, name, notes}), photos (JSONB), sources (JSONB), search_vector |
| 6 | `place` | type (HOSPITAL, CLINIC, RESCUE, AMBULANCE, SHELTER, HELPLINE, NGO, FEEDING_SPOT, LEGAL_AID, LAWYER, GROOMER, HOME_VET), slug, name, city, area, ward, address, latitude, longitude, phones (text[]), whatsapp, website, hours (JSONB), is_24x7, details (JSONB: services, donation_url, upi_id, fcra_registered, approving_body, source_url, source_date, note, email, price_note, service_areas, practice_area, enrolment_no, individual, consent_given_at, primary: "true" puts that contact first in colour without changing the A to Z order; set on NALSA 15100 by V10), verified_at, verified_by, verify_method, search_vector |
| 7 | `dog` | One table for both kinds of dog. kind (OWNED, RESCUE), owner_user_id (OWNED dogs), name, photo, breed_id, sex, birth_date, birth_date_is_approx, sterilised, microchip, city, health (JSONB: vaccinations [{name, given_on, next_due, vet}], parasite_treatments [{type: DEWORMING/TICK_FLEA, product, given_on, next_due}], allergies [], conditions [], medicines [{name, dose, from, to}], weights [{date, kg}], vet {name, phone, clinic}, emergency_contact {name, phone}), next_due_date (computed on save, indexed, for the due-soon list). RESCUE dogs also have: description, current_status (WITH_RESCUER, IN_FOSTER, ADOPTED, RETURNED, DECEASED), rescued_by, placements (JSONB list, newest first: {kind: FOSTER or ADOPTION, person_name, phone, email, area, start_date, end_date, reason_ended, home_check_notes, follow_ups, notes}). **Placements are private: never shown in the UI or exposed by public APIs in Phase 1** (decision 2026-12-13). Health Card data is visible only to its owner. Both hold personal data and fall under DPDP export and erasure. |
| 8 | `shop_link` | title, category, partner, url, image, price_text, last_checked_at |
| 9 | `suggestion` | user_id, target_type, target_id, message, status, reviewer_id, reviewed_at |
| 10 | `content_revision` | target_type, target_id, version, snapshot (JSONB), editor_id, created_at |
| 11 | `media_file` | storage_key, mime, size_bytes, width, height, uploader_id, visibility |
| 12 | `site_setting` | key (primary key), value (JSONB). Content the admin edits |
| 13 | `dog_world_properties` | prop_key (primary key), prop_value (NULL = not set), encrypted, description, updated_at. Every technical setting of the app |

Notes:
- **Persons in listings (database checks):** a LAWYER, or any listing with `details.individual = true`, cannot be PUBLISHED without `details.consent_given_at`; a LAWYER also needs `details.enrolment_no`. Only name, enrolment number, practice area and contact are shown for a person: no notes, prices, ratings or source line. Nobody is ranked: lists are A to Z.
- Cities are a plain `city` text column plus a small list in configuration (Bengaluru first), not a table.
- Search: Postgres full-text (`search_vector` generated columns + GIN indexes). One search query unions article, food_item, breed and place.
- Nearest: latitude/longitude with a bounding-box filter and Haversine ordering, indexed on (latitude, longitude). Switch to PostGIS only if needed.
- Later phases should follow the same style (for example one `listing` table for adoption, foster and lost-and-found posts with a `type` column).

## 5. Project structure and build

```
dog-world/
  AGENTS.md, CLAUDE.md       # agent instructions (CLAUDE.md imports AGENTS.md)
  settings.gradle            # includes db, backend, frontend
  build.gradle               # shared config, versions plugin, minimum Gradle version
  gradle/libs.versions.toml  # version catalog
  .run/                      # IntelliJ run configurations: build, run backend / UI / both, Flyway, tests, updates
  db/                        # build.gradle, Flyway migrations (src/main/resources/db/migration) + flyway tasks
  backend/                   # build.gradle, Spring Boot app (package org.dogworld); depends on db and bundles frontend dist
  frontend/                  # build.gradle, React + TS + Vite; Gradle tasks wrap npm
  docs/Plan.md, docs/Phase1.md
```

- No Gradle wrapper. Run with local Gradle: `$GRADLE_HOME/bin/gradle <task>` (or `gradle` if on PATH).
- Key tasks: `dependencyUpdates` (Gradle versions plugin), `build`, `test`, `:backend:bootRun`, `:backend:bootJar` (includes frontend build), `:frontend:npmInstall`, `:frontend:frontendBuild`, `:frontend:dev`, `:frontend:frontendTest`, `:frontend:lint`, `:frontend:outdated`, `:db:flywayMigrate`, `:db:flywayInfo`, `:db:flywayClean` (dev only), `:db:flywayValidate`.
- Final artifact: `backend/build/libs/dogworld-<version>.jar`, run with `java -jar`.
- No Spring profiles and no `.properties` or `.yml` files. Settings are rows in `dog_world_properties`; `org.dogworld.config.DatabaseSettings` (registered in `META-INF/spring.factories`) runs Flyway, reads and decrypts them before Spring Boot configures anything.
- Start-up arguments (VM argument or environment variable): database address, user, password and `dogworld.master-key`. See the README.
- Spring serves `index.html` for non-API, non-static routes so React Router works. API under `/api/v1`.
- Code style (project rule 6): plain controllers, services and repositories; no clever abstractions; short methods; clear names; comments only where the why is not obvious.
- Performance (project rule 10): paginate every list endpoint; avoid N+1 queries (fetch joins or projections); HTTP caching and gzip/brotli for static assets; cache public read-mostly content (Caffeine) and evict on publish; frontend code-splitting by route.
- Security (project rules 4 and 5): secure headers (CSP, HSTS in prod, frame-ancestors none), rate limiting on auth endpoints, input validation on every request, parameterised queries only, secrets encrypted in the settings table (only the database login and master key come from outside), dependency vulnerability check (OWASP dependency-check or `npm audit`) in the build (not added yet).
- Ubuntu target (project rule 9): media and logs under `/var/lib/dogworld` and `/var/log/dogworld` in prod; a sample systemd unit and env file under `deploy/` later.

## 6. API sketch (Phase 1)

- Public: `GET /api/v1/articles`, `/articles/{slug}`, `/foods?q=`, `/breeds`, `/breeds/{slug}`, `/directory?type=&openNow=&lat=&lng=`, `/directory/{slug}`, `/feeding-spots?city=`, `/ngos`, `/shop-links`, `/search?q=`, `/cities`, `/settings/public`.
- Auth: `POST /api/v1/auth/signup`, `/auth/signin`, `/auth/refresh`, `/auth/signout`, `/auth/signout-all`, `/auth/verify-email`, `/auth/reset-request`, `/auth/reset`.
- Emergency (public): `GET /api/v1/emergency?city=`.
- Users (OWNER/ADMIN): `GET /api/v1/admin/users?page=&size=`, `PUT /admin/users/{id}/enabled`, `PUT /admin/users/{id}/role`, `DELETE /admin/users/{id}`.
- Signed in: `GET/PUT /api/v1/me`, `POST /me/password`, `POST /me/resend-verification`, `GET /me/sessions`, `DELETE /me/sessions/{id}`.
- Health Card (owner only): `GET/POST /api/v1/me/dogs`, `GET/PUT/DELETE /api/v1/me/dogs/{id}`, `GET /api/v1/me/dogs/due-soon`.
- User, later: `/me/saved`, `POST /me/suggestions`, `GET /me/export`, `DELETE /me`.
- Admin (OWNER/ADMIN): CRUD for each content type under `/api/v1/admin/...`, publish/unpublish, revisions, suggestions review, users and roles, settings. No API for rescue `dog` records or placements in Phase 1.

## 7. Launch content targets

- About 10 first aid guides (poisoning, road accident, heatstroke, bleeding, choking, seizures, vomiting and diarrhoea, tick fever signs, eye injury, birthing problems), each reviewed by one of Rishi's vets.
- About 60 foods and plants in the checker.
- About 25 breeds: all recognised Indian breeds (Rajapalayam, Chippiparai, Mudhol Hound, Gaddi, Kombai if confirmed) plus INDog and the breeds most common in Bengaluru.
- About 30 verified directory entries in Bengaluru.
- GBA-approved feeding spots (need the official list).
- 3 to 10 partner NGOs with their own donation links.
- 20 to 40 affiliate shop links (Supertails, Heads Up For Tails on-site only, Amazon).

Rishi, 2026-12-24: keep the full plan. Launch waits until every target above is met.

## Visual design

Approved by Rishi 2026-12-13. Research: https://claude.ai/artifact/Y1tFrfupzWMyAnpvcCZMr4

- Colours are defined only in `frontend/src/index.css` (light and dark, following the device setting). `theme.test.ts` checks WCAG 2.2 AA contrast for the pairs used together.
- Deep teal `#0F766E`: header, links, ordinary buttons. Marigold `#F59E0B`: only the single most important action on a page, with dark text. Red `#DC2626`: only the Emergency button and urgent warnings. Off-white `#FAFAF7` page, slate `#1E293B` text. Status colours always come with an icon or words. No olive, mustard, brown or chartreuse.
- Mobile first. Noto Sans, served from our own jar (Kannada and Devanagari fonts when those languages come). Body text 16 px or more. Tap targets 44 px or more. One clear main action per page. Red Emergency button on every page; phone numbers are `tel:` links.
- Core Web Vitals "good" (LCP under 2.5 s): keep the JavaScript small (not yet measured).
- Respect reduced motion. No dark patterns or pop-ups. Dog photos kind; injury images behind a warning.

## 8. DONE

- [x] Ideation (vision, audiences, features, phases) approved 2026-12-13
- [x] Research report (legal, shop, street dog law, directory, costs, DPDP)
- [x] Design (sitemap, roles, flows, pages, visual direction, data model) drafted
- [x] Plan.md and Phase1.md written
- [x] AGENTS.md (with CLAUDE.md importing it) written
- [x] 2026-12-13: Skeleton project (PENDING item 1): Gradle multi-module (db, backend, frontend), latest versions, update check tasks, one jar; `gradle build` passes and the jar runs against PostgreSQL 19
- [x] 2026-12-13: JWT auth: `app_user` and `user_token` (V2), sign-in, refresh with rotation and reuse detection, sign out, sign out everywhere, lock-out, first OWNER at startup, admin URL rule
- [x] 2026-12-13: Sign-up, email verification, password reset and change, password rules, privacy notice acceptance, signed-in devices (V3) (PENDING item 4, except the full leaked-password list)
- [x] 2026-12-13: Rate limiting on auth endpoints (PENDING item 6)
- [x] 2026-12-13: Sign-up, sign-in with "remember me", verify, reset, My account (profile, password, devices) and sign out in the web app (PENDING item 9)
- [x] 2026-12-13: Soft delete on every table and query (V6)
- [x] 2026-12-13: Emergency helplines, rescue groups and hospitals seeded as not yet checked (V7); made-up samples marked deleted
- [x] 2026-12-13: Weak-password rules by pattern (PENDING item 4)
- [x] 2026-12-13: Local setup and run instructions in the README (PENDING item 2)
- [x] 2026-12-13: Behaviour tests with Mockito and Vitest; `integrationTest` task for start-up, migrations and queries
- [x] 2026-12-13: All settings in `dog_world_properties` with encrypted secrets; no `.properties` or `.yml` files (V4)
- [x] 2026-12-13: Email sending through SMTP, off by default
- [x] 2026-12-13: Sign-in delays instead of account lock-out
- [x] 2026-12-13: Role rules (`AccessPolicy`) and user management API (PENDING item 5)
- [x] 2026-12-13: `place` table, Emergency API and page (V5); colour theme, Noto Sans and dark mode
- [x] 2026-12-15: Legal help page and API, `article` table (V8); 4 legal aid organisations, 1 hidden draft and 10 FAQ answers with sources (V9); lawyer consent rule
- [x] 2026-12-15: Questions page and API: 17 FAQs on rescue, sterilisation, feeding and neighbours (V11), with a topic and a vet-review flag
- [x] 2026-12-15: NALSA 15100 is the primary (accent) contact on Legal help, by a flag (V10)
- [x] 2026-12-15: Home vets and Grooming at home pages and API: 3 home vet businesses, 1 groomer, 1 hidden draft (V9); new place types
- [x] 2026-12-15: The 12 migrations folded into one, `V1__initial.sql` (V-numbers in the lines above are the old files); unused `app_user` columns dropped; made-up samples removed
- [x] 2026-12-15: Frontend shell (PENDING 8): header with Explore menu and search, phone bottom bar with "More" sheet, footer, route-level code splitting; sections listed once in `frontend/src/nav.ts`
- [x] 2026-12-15: UI for every Phase 1 page with sample data (UI-first), 44 new Vitest tests; server side still to do (PENDING 10 to 13)
- [x] 2026-12-15: IntelliJ run configurations in `.run/`; `bootRun` and Flyway default to the development database on port 5433
- [x] 2026-12-24: Launch content seeded in V3 (PENDING 16, first pass): 10 first aid guides (IN_REVIEW, cannot publish until a vet signs), 59 foods and plants (24 toxic, 23 caution, 12 safe, India-specific items such as tamarind, areca and paan, sago palm, oleander and datura), 27 breeds (10 Indian first), 5 street dog law guide sections. Written in our own words from PDSA, RSPCA, Blue Cross, RVC, VCA, Merck Veterinary Manual, ASPCA, Pet Poison Helpline, AKC and ICAR-NBAGR; every row lists sources and the date checked. Applied cleanly after V1 and V2 on PostgreSQL 19.
- [x] 2026-12-24: Migration V2: food_item, breed, dog, shop_link, suggestion, content_revision, media_file, site_setting; article and place extended; full-text search indexes; rough map positions for the 25 V1 places (`details.location_approx`) (PENDING 3, 10)
- [x] 2026-12-24: Server side for every Phase 1 module: knowledge (first aid, foods, breeds, street dog guide), directory (filters, nearest first, feeding spots, NGOs), shop links, search, Health Card, my data (saved items, suggestions, export, delete account), admin API with revisions (PENDING 11, 12 API, 13 API, 23 API)
- [x] 2026-12-24: Every Phase 1 screen reads from the API; sample data removed; admin panel wired (dashboard, mark checked, publish, suggestions, users and roles, home notice, settings); not-found page and error boundary; "something wrong?" reports; Your data on My account; 167 frontend tests on a fake server (PENDING 13, 26 wiring)
- [x] 2026-12-24: Audit bugs fixed: map in the jar (security policy and marker class), 404 page, `settings set --help`, directory from the database
- [x] 2026-12-24: End-to-end run of the jar on a freshly migrated database (V1 to V3) with Playwright (see "Where we are")
- [x] 2026-12-24: `scripts/local.sh` and `docs/Local.md` to install, start, stop and update the app on Rishi's Kubuntu machine for the Phase 1 review (own PostgreSQL container on port 5434, review settings, first OWNER, review checklist). Rehearsed in the cloud from a clean clone: setup, start, stop, restart, status, update, port-in-use and dirty-checkout refusals, and all 63 Playwright tests against the installed app pass

## 9. PENDING

Order is the build order. Days are rough. Item numbers are kept when an item moves to DONE, because code and docs refer to them.

3. [x] Done 2026-12-24 (V2)
10. [x] Done 2026-12-24 (V2)
11. [x] Done 2026-12-24: API and screens. Photos added 2026-12-24 (item 14); the photo is set only through the owner's own dog.
12. [x] Admin panel: dashboard, mark checked, publish, suggestions, users and roles, home notice, History, vet review entry, and the add and edit forms for places (with feeding spots and exact map positions), guides, foods and breeds are done (2026-12-24). Shop links (add, edit, publish, hide) and breed photos with permission records (item 32) added later on 2026-12-24. Done
13. [x] Done 2026-12-24: all read from the API
14. [x] 2026-12-24: Health Card photos only (Rishi). LocalDiskStorage under `dogworld.media-dir`; saved as JPEG (Java has no WebP writer), 1600 px, EXIF and GPS removed; owner only
15. [x] 2026-12-24: installable (manifest, icons, shortcuts) and offline after one visit for Emergency contacts and vet-reviewed first aid (Rishi: yes, in Phase 1). Hand-written service worker in `frontend/src/offline`
16. [ ] Content review: the V3 first pass needs a named vet for each first aid guide, food and breed (set `reviewer` and `reviewed_at`), a lawyer for the law guide, and a native speaker to check the Hindi, Kannada and Tamil names in `aliases`. Kombai, Bakharwal and Rampur Greyhound have no reliable size data yet. Web pages could only be read through search summaries in the cloud (direct fetches are blocked), so a reviewer should open each source link once. Photos still to add.
17. [ ] Tests: JUnit 5 with Mockito and Vitest with each feature (ongoing). Playwright key flows added 2026-12-24 (`frontend/e2e`, `npm run e2e` against a running app; 7 flows pass)
18. [ ] Accessibility and performance pass. Done in the cloud 2026-12-24:
    - axe (WCAG 2.2 AA), light and dark: 23 public pages, plus My account, the Health Card (every tab and the printable card) and every admin section and form. No serious or critical problems (`e2e/accessibility*.spec.ts`).
    - Lighthouse 13.9 (phone settings, the cloud container's CPU): accessibility, best practices and SEO 100 on 10 main pages; performance Home 98, Breeds 96, First aid 94, a guide 94, Street dogs 94, a breed 92, Is it safe? 91, Search 91, Emergency 91, Directory 89. Largest paint about 2.8 s on pages that wait for data. Fixed on the way: content that jumped as lists arrived (footer, Emergency's night card and guides, the food list), a skipped heading level in the directory.
    - Screen reader, simulated: the accessibility tree of 9 main pages was read as a screen reader would (headings, landmarks, link and button names, skip link, tab order). Fixed: every page had the same browser title and page changes were silent (the title now names the page, and focus moves to the new page's heading); "Call", "WhatsApp" and "Directions" in lists now name the place.
    - Not possible in the cloud, still to do by a person: listening with a real screen reader (TalkBack on Android, VoiceOver on iPhone), speed on a real mid-range phone and Indian mobile network, and map tiles in a real browser.
19. [ ] Legal pages text: terms, privacy notice (DPDP-ready), grievance officer, medical disclaimer, affiliate disclosure (day 9)
20. [ ] Rishi checks each emergency contact by phone and marks it verified (32 shown, one hidden draft); 24x7 claims; 1533 under GBA
21. [ ] Email: Rishi registers with ZeptoMail; fill the mail settings, switch `dogworld.email.enabled` on and send real verification and reset emails (before going live)
22. [ ] Emergency page, the rest: after-hours card (9 pm to 8 am, 24x7 hospitals first) and the top 5 first aid guides (shown once a vet signs) are done 2026-12-24. Still to do: city picker (only when a second city is added), open-now hospitals nearest first, offline after one visit (done, item 15)
24. [ ] FAQs: a lawyer reviews the 10 legal answers and the legal parts of the 17 general ones, and a vet reviews the four medical ones (injured dog, puppies alone, sterilisation and biting, dog bite); the PIB press release could not be opened (marked in its rows), so check it; the BBMP FAQ was written under the 2001 ABC Rules. Legal help: a lawyer reviews the 10 FAQ answers (set `article.reviewer` and `reviewed_at`); check the answers against the 22 Aug 2025 and 19 May 2026 Supreme Court texts and the official ABC Rules 2023 (we could read only summaries); find BNS section 356's text; add Sahavarthin's contact, and any lawyer who agrees to be listed (see README)
25. [ ] Home vets and grooming: Rishi checks each business by phone and marks it verified; Pet Fit India details from Rishi; Tail It Easy contact; replace the Paws Nexus source if its site changes
26. [x] 2026-12-24: Rishi approved the current screens as the base; later changes come as small fixes. Phone bottom bar confirmed: Home, First aid, Find a vet, Health Card, More
27. [ ] Map tiles (the URL is now the setting `dogworld.map.tile-url`, and the security policy follows it). Rishi, 2026-12-24: start with OpenStreetMap for the quiet launch and switch to a tile provider before any publicity. Not checked in the cloud (tiles are blocked there)
23. [x] My data: suggestions, download my data, delete my own account, and save buttons with a Saved list on My account (2026-12-24)
28. [ ] 2026-12-24: Spring Boot 4.2.1, Flyway 13.15.0 and the npm patches are in. TypeScript 7 waits until typescript-eslint supports it (8.77 allows TypeScript below 6.1). The signed-out 401 is fixed: `/auth/refresh` without a cookie answers 204. An unknown `/api/...` address still answers 401 to a signed-out caller on purpose: deny by default, and it does not reveal which addresses exist
29. [ ] Support page: rescue groups are listed with their phone and website, marked "not yet checked" (Rishi, 2026-12-24); a Donate button appears once a group has a donation page. Rishi to send donation pages
30. [x] 2026-12-24: Search snippets use the summary, or the body without Markdown marks
31. [x] 2026-12-24: Search is limited per address (`dogworld.rate-limit.search-ip`, 60 a minute)
32. [x] 2026-12-24: Breed photos from partner NGOs (Rishi: only with written permission, recorded for each photo, credited to the NGO). Admin panel, Content, Breeds, Photos: upload with a description, the credit, and the permission record (given by, date, where the written note is kept), up to 6 per breed. Stored in `breed.photos` as `{media_id, alt, credit, permission: {given_by, given_on, kept_at}, added_by, added_at}`; the breed page shows the photo and credit only, served from `/api/v1/media/public/{id}`. Still to do: Rishi asks the NGOs for photos. Public uploads stay limited to Health Card photos
33. [ ] Phase 2 language order (Rishi, 2026-12-24): Hindi first, then Kannada. Phase 1 launches in English

## 10. Assumptions

- Rishi's machine has JDK 25, a local Gradle install at `$GRADLE_HOME` (latest release), Node.js 26.15 with npm, and Docker for PostgreSQL (confirmed).
- PostGIS may not be installed locally; Phase 1 uses lat/long with Haversine until it is.
- No email server yet: nothing is sent while `dogworld.email.enabled` is `false`; a developer can have verification and reset links logged with `dogworld.email.log-links`. ZeptoMail SMTP is plugged in later through settings only; its rows exist with NULL values.
- Single city (Bengaluru) in the data at launch, but the model supports more cities.
- English only at launch; all UI text goes through i18n files.
- Map tiles from OpenStreetMap are fine for low traffic; switch to a tile provider if usage grows (OSM tile usage policy).
- Content (first aid, breeds, foods) is written originally, reviewed by Rishi's vets, and cites sources by link.

- 2026-12-13: no `psql` or PostgreSQL server is installed on WolferHQ itself; PostgreSQL runs in Docker. Port 5432 is used by another project's container (`opspro-postgres-dev`, PostgreSQL 17), so Dog World should use its own container (README, port 5433).
- 2026-12-13: PostGIS is not installed.
- `GRADLE_HOME` is set in `~/.bashrc`; non-interactive shells do not see it, but `gradle` is on PATH.

## 11. Risks and gotchas

- **10-day target is tight for one person.** Content entry and vet review are the long poles, not code. Start content in parallel from day 2.
- **Medical liability.** No first aid article goes live without a named vet reviewer and date. Disclaimer on every medical page.
- **Directory accuracy.** Wrong numbers in an emergency are dangerous. Every entry needs verified-by and date; 90-day re-verification warnings.
- **Feeding spot law.** Only show officially approved spots; unofficial spots could expose feeders to penalties and liability (Supreme Court orders 2025-2026).
- **ADMIN vs OWNER rules** are easy to get subtly wrong (password reset, session revoke, role change by indirect endpoints). Centralise checks and test every path.
- **Last OWNER.** The last active OWNER cannot be disabled, deleted or demoted; keep the bootstrap path documented.
- **Spring Boot 4 / Jakarta / Java 25 compatibility** of some libraries (e.g., older plugins). Prefer libraries with Boot 4 support.
- **Flyway and PostgreSQL versions:** newest Postgres releases need a matching `flyway-database-postgresql` module version.
- **Frontend inside jar:** routing fallback to `index.html` must not swallow `/api` or static assets; cache headers for hashed assets.
- **No Gradle wrapper:** builds depend on the local Gradle; `minimumGradle` in `build.gradle` rejects older ones. Record the version used in this file.
- **DPDP deadline 13 May 2027:** consent notice, export, erasure, breach plan must be in place before then.
- **Copyright:** don't copy text or lists from PDSA, ASPCA, Merck; write originals and link.
- **Affiliate rules:** Heads Up For Tails bans social-media traffic; disclose affiliate links clearly.
- **Health Card reminders** are in-app only in Phase 1; users who don't open the site won't be reminded. Email or WhatsApp reminders come in Phase 2.
- **Health Card is not medical advice:** show vaccine schedules as the owner's records, not recommendations, unless vet-reviewed.
- **Two-step deferred:** OWNER/ADMIN accounts are protected only by password, sign-in delays and rate limits until Phase 2. Use long unique passwords for admin accounts.
- **No audit log in Phase 1:** admin changes are not attributed except through `content_revision` (editor and time) and `updated_by`. Added in Phase 2.
- **Private dog placement data** (adopter and fosterer names, phones) is personal data: never log it, never expose it in public APIs, include it in DPDP export/erasure.
- **Table count creep:** later phases must reuse tables with a `type` column and JSONB where sensible (project rule 7); review before each new migration.
- **Always-latest versions** can bring breaking changes; upgrade one thing at a time and run the full test suite after each.
- **Sample data in the UI:** pages marked "Sample content" are not wired to the server yet. The sample first aid, food, breed and street dog texts are unreviewed; the three feeding spots are made up and named "Sample"; Health Card dogs and admin users are made up. Never launch with these files in place.
- **Main JavaScript bundle is about 141 KB gzipped,** mostly React, React Router and TanStack Query; every page besides Home, Emergency and sign-in loads on demand. Measure LCP on a slow phone in PENDING 18.
- **Unverified research items:** 1533 helpline status under GBA, GBA feeding spot list availability, CARE contact numbers.

- **Databases made before 2026-12-15** (from the old 12 migrations) fail Flyway validation against the single `V1__initial.sql`. Only development databases existed; drop and recreate them (`docker rm -f dogworld-postgres && docker volume rm dogworld-pgdata`, then "Start dev database").
- **From now on, never edit `V1__initial.sql`** once the app runs anywhere that matters: add V2, V3 and so on.
- **No dependency vulnerability check in the build yet:** run `npm audit` by hand; nothing checks the Java libraries.
- **Token table growth:** tokens are never removed, and each refresh adds a row (up to about one per 15 minutes of use per device). Indexes skip deleted rows, so speed holds, but storage grows. Decide on archiving before launch.
- **Soft delete and the right to erasure:** a deleted account keeps its name and email. Under DPDP an erasure request needs the personal fields blanked (anonymised) while the row stays; build that with "delete my account" (PENDING 23).
- **A deleted email can sign up again** as a new account. To keep someone out, disable the account instead.
- **Pattern rules are weaker than a leaked-password list:** a common leaked password that fits no pattern is accepted.
- **PostgreSQL 19 is newer than Flyway has verified** (Flyway 13.15.0 is verified up to 18). Migrations work, with a warning. If something misbehaves, use PostgreSQL 18.
- **TypeScript is held at 6.0.x:** typescript-eslint 8.77.0 still does not support TypeScript 7 (it needs below 6.1). Upgrade when it does.
- **Flyway version is set by us** (13.15.0), ahead of the version Spring Boot 4.2.1 manages. Run the tests after every Spring Boot upgrade.
- **Gradle 10:** the build prints a deprecation warning (`Project.getProperties`) that comes from a plugin, not our scripts.
- **JWT secret:** anyone who has `dogworld.jwt.secret` (and the master key) can make a token for any user. Keep it out of git and logs, use a different one per environment, and changing it signs everyone out of their access tokens.
- **Stolen tokens:** the access token is short-lived and kept in memory; the refresh cookie cannot be read by scripts, rotates, and reuse ends that sign-in.
- **Revocation costs a query:** every signed-in request checks the sign-in in the database. Fine for one server.
- **Repository queries are not in the unit tests:** unit tests mock the database. The hand-written queries are checked by `gradle :backend:integrationTest`, which `gradle build` does not run; run it after changing a query, entity or migration.
- **A reload in the middle of a refresh** can leave the browser with a used cookie, which ends that sign-in; the person signs in again.
- **No email is sent yet:** new users cannot verify their email or reset a password until ZeptoMail is set up and switched on.
- **Unverified email has no limits yet:** nothing that needs a verified email exists so far.
- **Guessing from many addresses:** accounts are never locked, so someone with many addresses can keep guessing one account, slowed only per address. Long passwords and the common-password list are the defence until two-step sign-in. Counts are held in memory and reset on restart.
- **The master key** (`DOGWORLD_MASTER_KEY`) decrypts every stored secret. Lose it and they must be entered again; leak it together with the database and they are exposed. Keep it out of git, and back it up apart from the database.
- **Settings are read once, at start-up.** Restart after changing one.
- **A granted OWNER cannot be removed by anyone else** (by design). Only that OWNER can step down, or the database can be edited.
- **Emergency contacts are unchecked.** They are shown because Rishi asked, each marked "not yet checked: call to confirm" with its source. Several come from third-party directories. Differences to settle: VOSD's website gives +91 97597 50660, another list 080 4074 1410; Papa's, Sudheeksha and Dr. Santa have different numbers in different lists (the one with a readable source is shown); Neha (Yelahanka) could not be found anywhere and is a hidden draft. PFA says it cannot rescue dogs. 1962 is mostly for farm animals.
- **Behind a proxy (prod):** Caddy or Nginx must pass the original Host and protocol, or the Origin check refuses sign-in.
- **bootRun does not serve the React pages** unless the frontend was built into the jar; use `:frontend:dev` while developing.

- **Lawyer listings (Bar Council of India Rule 36).** Advocates may not solicit work. The Madras High Court (P.N. Vignesh case, reported by Bar & Bench, 3 Jun 2025) held that JustDial/Sulekha-style listings broke the rule. So Dog World lists no lawyer unless the lawyer asked to be listed (consent date recorded), and shows only name, enrolment number, practice area and contact: no ranking, ratings, fees, reviews or "top lawyer" wording. Rows come only through the admin (SQL until the panel exists). Ask a lawyer to confirm this approach.
- **The legal FAQ is not reviewed by a lawyer.** Every answer says so. Written from news reports, summaries (SCC Online, Animal Writes) and official contact pages; the Supreme Court PDFs and the ABC Rules text could not be read in full by the tool. Open points that the FAQ says plainly are unclear: gated societies, and a feeder's liability outside institutions. The GBA's 450 feeding centres come from a news report of 14 Feb 2026, not the notification.
- **FAQ sources.** The 17 general FAQs use one source nobody here could open, the PIB press release (its rows say so). The BBMP FAQ and two Deccan Herald articles were read in full on 2026-12-15 and confirm the points used (V12 removed their "could not open" label); the Deccan Herald piece itself says BBMP's July 2024 guidelines have been slow to take effect. The WHO rabies page was read (wash for at least 15 minutes; it gives no day count for vaccination, so the answer says "as soon as you can, ideally the same day"). CUPA's rescue hours are those of its Trauma and Rescue Centre (10 am to 5 pm, every day), not a helpline. Praana's 24/7 ambulance is unconfirmed. Milaap's direct-to-hospital payout is the company's own claim.
- **Home vet and grooming prices change.** They are stored as a dated note ("as listed on their site on 15 Dec 2026"). Vetic's ₹399 is shown on its page as a limited-time offer. Paws Nexus was first found on a pages.dev address that looks like a test site; its own site pawsnexus.in shows the same clinic and is used as the source. Dog World does not vouch for any of them.
- **Individuals in other lists.** A home vet or groomer who is a person (not a business) gets `individual = true` and needs recorded consent too.
- **First aid is hidden on a live site until a vet signs.** All 10 guides are IN_REVIEW. With `dogworld.content.preview-in-review=false` (the default) the First aid page shows only "waiting for a vet" and a link to Emergency, and the Emergency page's top guides are empty. Set it to true only on a development or review machine.
- **Map positions are rough.** The 25 V1 places have area-centre coordinates (`details.location_approx`); "nearest first" says "about N km", the entry page says the pin is the rough area, and directions use the address, not the pin. Admins should set exact coordinates when they check a place.

## 12. Open questions

- Closed 2026-12-24: only an OWNER makes someone an ADMIN; an OWNER is removed only by a direct database change (Rishi, 2026-12-13).
- Closed 2026-12-24: launch with the Indie dog-head logo (can be replaced later); partner NGO photos only with written permission; keep the full launch content targets; Hindi before Kannada in Phase 2.
- Open: when a photo is replaced or deleted, its file is removed from disk (the row is only marked deleted). Asked Rishi whether that fits the soft-delete rule.

## 13. Environment log

Since 2026-12-15 everything runs in Claude's cloud environment (Ubuntu 24.04 container): OpenJDK 25.0.5 (Ubuntu package), Gradle 9.9.4, Node.js 26.15.0, Docker 29.9.3 and PostgreSQL 19.0 (`postgres:19` image, port 5433). The container is fresh for each work session, so these are installed again each time.

2026-12-24 (cloud): OpenJDK 25 (Ubuntu package), Gradle 9.9.4, Node.js 26.15.1, Docker with `postgres:19` (PostgreSQL 19.0). Maven Central answered 429 through the cloud proxy, so a Gradle init script (`~/.gradle/init.d/mirror.gradle`, not in the repo) used Google's mirror of Maven Central. Flyway warns that PostgreSQL 19 is newer than the versions it was verified with (18); migrations and queries work.

2026-12-24: Rishi wants the full Phase 1 app running and reviewed on WolferHQ (Kubuntu 26) before buying a DigitalOcean droplet. The app runs there with `scripts/local.sh` (see `docs/Local.md`); code changes are still built and tested in the cloud.

Recorded 2026-12-13 on WolferHQ.

| Tool or library | Version | Note |
| --- | --- | --- |
| Ubuntu | 26.04.1 LTS | |
| JDK | 25.0.1 (Oracle) | |
| Gradle | 9.9.4 (`/home/wolfer/software/gradle-9.9.4`) | latest; minimum enforced by `build.gradle` |
| Node.js | 26.15.0 | upgraded by Rishi |
| npm | 12.2.3 | |
| Docker | 29.8.1 | |
| PostgreSQL | 19.0 (Docker image `postgres:19`) | used by `integrationTest` and app checks; no local server installed |
| Spring Boot | 4.2.1 (2026-12-24) | brings Spring Framework 7.1.0, Spring Security 7.2.0, Hibernate 7.4.15 |
| Spring Modulith | 2.2.0 | |
| Flyway (library and Gradle plugin) | 13.15.0 (2026-12-24) | |
| PostgreSQL JDBC driver | 42.7.15 | |
| Bouncy Castle (bcprov-jdk18on) | 1.87 | needed for Argon2id |
| Testcontainers | 2.0.5 | `integrationTest` only |
| Noto Sans (`@fontsource-variable/noto-sans`) | 5.3.1 | served from the jar |
| Spring Boot mail starter | 4.2.1 | SMTP |
| Gradle versions plugin | 0.67.0 | new plugin id `io.github.ben-manes.versions` |
| Gradle node plugin | 7.1.0 | |
| React / React DOM | 19.3.1 | |
| React Router | 8.5.4 | |
| TanStack Query | 5.108.7 | |
| i18next / react-i18next | 27.2.13 / 18.0.3 | |
| Vite | 8.4.4 | |
| TypeScript | 6.0.3 | 7.0.2 is available |
| Tailwind CSS | 4.3.5 | |
| Vitest / jsdom | 5.1.2 / 31.3.0 | |
| Testing Library (react / jest-dom) | 16.3.3 / 8.0.0 | |
| ESLint / typescript-eslint | 10.17.0 / 8.76.0 | |
| Prettier | 3.10.3 | |
| Playwright | 1.66.0 | config only, no tests or browsers yet |

Not added yet (they come with the pages that need them): shadcn/ui, Lucide icons, Leaflet.
