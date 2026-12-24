# Dog World: Plan

> **Source of truth.** This file holds the overall, high-level plan for Dog World. `Phase1.md` holds the detailed Phase 1 implementation plan and tracker. Later sessions must read both before doing any work, and must update them when decisions change.

- Owner: Rishi (sole OWNER, Grievance Officer)
- Last updated: 2026-12-15
- Current stage: Phase 1 implementation. UI for all Phase 1 pages built with sample data, waiting for Rishi's review before the server side. Accounts, roles, settings from the database, the Emergency, Legal help, Home vets, Grooming and Questions pages are built (with unchecked data); other content pages, Health Card and admin panel are next (Phase1.md, "Where we are").
- Repository folder: `/home/wolfer/GIT/dog-world` on WolferHQ
- Timezone: Asia/Kolkata

Related documents (drafts written during ideation and design):
- Ideation doc: https://claude.ai/artifact/6gRXxSywRcxHXN9czsEKhD
- Design doc: https://claude.ai/artifact/Gv6p8t27CkTG64ERdLpmvM
- Research report "Dog World launch research" (legal, shop, street dog law, Bengaluru directory, costs, DPDP), kept in the project files.

---

## 0. Project rules (from Rishi, apply to all work)

1. Dog welfare is the highest priority.
2. The website should be as helpful and accurate as possible for feeders, rescuers, people fostering and pet parents.
3. Automatically keep all versions, dependencies and artifacts updated to the latest versions. (Check at the start of every work session with `gradle dependencyUpdates` and `npm outdated`; upgrade, re-test, record versions in Phase1.md.)
4. User security is critical.
5. System stability and security are critical.
6. Write all code in a simple, human-readable and understandable way. Simplicity is the guiding principle.
7. Avoid too much normalisation in the database. Keep the number of tables, sequences and views reasonable. Use JSONB columns for small nested lists instead of extra tables. (Phase 1 target: about 13 tables.)
8. After each code or config change, write or update the related unit tests and test by running the app where possible.
9. Code runs on Rishi's local Linux machine or a managed Linux VPS, both likely Ubuntu.
10. Focus on performance and efficient code at all times.
11. Write every test to check real behaviour, never only to make it pass or to raise line coverage. Unit tests mock the database, storage, files and other external dependencies with Mockito. Details in `AGENTS.md` (Testing).
12. Soft delete only: the app never removes a row. Deleting sets `deleted_at` and `deleted_by`; every table has both, and deleted rows are never shown.

## 1. Vision, mission, principles

**Vision:** every dog in India has someone to call, someone to adopt it, and someone to speak for it.

**Mission:** connect dogs in need with the people, NGOs, vets and money that can help them, and give pet parents the knowledge to keep their dogs healthy. Built purely as sewa (service).

**Guiding principles** (they decide every trade-off):
1. The dog's welfare comes first. When speed and safety conflict, safety wins.
2. Emergencies beat everything. The Emergency button is one tap from every page, works on slow phones, and never sits behind a login.
3. Trust is earned and shown. Verification badges, sources and last-checked dates everywhere.
4. Sewa, not sales. No dark patterns. Dog World never sells dogs or puppies.
5. India first. Mobile first, UPI-first payments later, Indian law respected (PCA Act 1960, ABC Rules 2023, DPDP Act 2023, IT Rules 2021).
6. Accuracy and humility in medical content. Vet-reviewed, dated, always "go to a vet" for serious signs.
7. Privacy by default. Reporters can stay anonymous to the public; no exact home addresses public.
8. Simple to run. One jar, one database, one person can operate it.

## 2. Who we serve

| Group | Needs most |
| --- | --- |
| The dog (owned, street, injured, surrendered) | Fast help, a safe home, a voice |
| Pet parents | Reliable health info, food and products, emergency help, relocation |
| Adopters | Honest dog profiles, fair and clear process |
| Fosterers | Supplies, vet support, recognition, clear end point |
| Rescuers and feeders | Funding for treatment, a way to report cruelty, backup |
| Partners (NGOs, shelters, vets, transporters) | Reach, donations, adoption pipeline, bookings |
| Donors | Proof that money reached the dog, tax receipt where possible |
| Volunteers and admins | Simple queues and clear rules |

Three moments the design is tested against: **panic** (dog hurt now, reach a phone number in about 10 seconds), **commitment** (adopt or foster, clear and respectful), **giving** (trust, pay in a few taps, see the outcome).

## 3. Full feature list

Rishi's original 11 features, plus all recommended additions (Rishi: "keep them all").

| Feature | Phase |
| --- | --- |
| User accounts, login (email + password, JWT), RBAC (OWNER, ADMIN, USER) | 1 |
| Google sign-in (optional) | Later |
| Emergency button and Bengaluru emergency page (24x7 hospitals, rescue, helplines, after-hours card) | 1 |
| First aid and medical knowledge base (vet-reviewed) | 1 |
| Toxic food checker ("Is it safe?") | 1 |
| Breeds knowledge base (allergies, risky foods, prone diseases; Indian breeds first) | 1 |
| Vet and rescue directory with map (verified) | 1 |
| Street dogs: law and feeder guide; approved feeding spots (GBA in Bengaluru, local body elsewhere) | 1 |
| Support an NGO: links to partners' own donation pages (no money through Dog World) | 1 |
| Shop as affiliate links | 1 |
| Health Card: each user's dogs with vaccinations, deworming, allergies, conditions, medicines, weight, vet; due-soon reminders shown in the app; printable card | 1 |
| Health Card email or WhatsApp reminders (need an email or messaging service) | 2 |
| Admin panel: content, suggestions, users and roles, settings | 1 |
| Private dog records with adopter and fosterer history (stored, not shown in UI) | 1 (data), 2 (admin screen) |
| Two-step verification (TOTP) for OWNER and ADMIN | 2 |
| Audit log of admin actions | 2 |
| Adoption listings and workflow | 2 |
| Foster network | 2 |
| Lost and found | 2 |
| Cruelty reports: private intake, moderated, ward-level public view | 2 |
| Donation cases linked to NGO pages or Milaap campaigns (no money through Dog World) | 2 |
| Feeders and ABC drive listings (AWBI-recognised organisations only run ABC) | 2 |
| Blood donor dog registry | 2 |
| Volunteer sign-up | 2 |
| Hindi, then Kannada | 2 |
| Phone or WhatsApp OTP login | 2 |
| Dropship accessories (after GST registration) | 3 |
| RazorPay checkout (shop first) | 3 |
| Pet relocation quotes via verified transporters | 3 |
| On-site donations, tax receipts (needs legal entity) | 3 |
| Transparency page (money in and out) | 3 |
| Verified-seller marketplace (needs entity, GST/TCS, RazorPay Route eligibility) | 3 |
| Live ambulance / rescue dispatch to partners | 4 |
| Regional languages | 4 |
| FCRA and CSR funding | 4 |
| Volunteer moderators with city-scoped permissions | 4 |
| Move media from local disk to S3-compatible storage | 4 |

Never build: any sale of dogs or puppies; open user-to-user marketplace before moderation exists.

## 4. Phases and gates

| Phase | Scope | Gate to start the next phase |
| --- | --- | --- |
| 1. Help now (target about 10 days) | Accounts and roles, Health Card, emergency, first aid, food checker, breeds, directory, street dog guide and feeding spots, NGO links, affiliate shop, admin | Phase 1 live; partner NGOs signed in Bengaluru |
| 2. Homes and voice (no entity needed) | Health Card reminders by email or WhatsApp, adoption, foster, lost and found, cruelty intake, linked donation cases, feeders and ABC, blood donors, volunteers, Hindi, phone OTP | GST registration (for the shop); entity and a second director (for donations) |
| 3. Money | Dropship, RazorPay, relocation, on-site donations, tax receipts, transparency, marketplace | Partners who respond around the clock |
| 4. Scale | Live dispatch, regional languages, FCRA/CSR, volunteer moderators, S3 | n/a |

Hard date: DPDP duties start **13 May 2027**. Accounts and stored personal data must be compliant before then.

## 5. Decisions log

| Date | Decision |
| --- | --- |
| 2026-12-12 | Stack: Java + Spring Boot backend, React frontend, PostgreSQL, single jar deploy, Gradle build. |
| 2026-12-12 | Work is staged: ideation, design, planning, implementation, testing, deployment, with sign-off at each stage. No code before plan approval (plan approved 2026-12-13). |
| 2026-12-13 | Legal entity: open to it but delay as long as sensible; entity-dependent features come last (Phase 3). |
| 2026-12-13 | Shop: interested in dropshipping and verified sellers; start with affiliate links in Phase 1. |
| 2026-12-13 | Launch city: Bengaluru. Rishi will gather contacts via WhatsApp groups and Instagram, and knows a couple of organisations. |
| 2026-12-13 | Team: none until at least Phase 2. More people, including more OWNERs, will join later. |
| 2026-12-13 | Emergency: verified directory with click-to-call in Phase 1; live dispatch wanted in future. |
| 2026-12-13 | Budget: about 5,000-6,000 INR a month total for Phase 1 and 2. |
| 2026-12-13 | Name "Dog World" is final. No domain yet; buy it when ready to deploy to a VPS. |
| 2026-12-13 | Keep all recommended additions. |
| 2026-12-13 | Support feeders and ABC drives; comply with RWAs only as far as the law requires. Show only feeding spots approved by GBA (Bengaluru) or the local body elsewhere. |
| 2026-12-13 | Accounts and login from day 1. RBAC roles OWNER, ADMIN, USER (details in section 7). |
| 2026-12-13 | Rishi is the Grievance Officer and will be named on the site. |
| 2026-12-13 | Rishi knows vets who will review first aid content. |
| 2026-12-13 | Do not simplify scope now. |
| 2026-12-13 | Deployment and domain come later, after the app is fully functional on Rishi's machine and he buys a managed Linux VPS. |
| 2026-12-13 | Build: no Gradle wrapper; use local Gradle from `$GRADLE_HOME`. Separate modules for db (Flyway), backend and frontend. |
| 2026-12-13 | Project rules adopted (section 0): welfare first, latest versions, security, simplicity, few tables, tests after every change, Ubuntu targets, performance. Data model simplified: one `place` table for vets, rescue, helplines, NGOs and feeding spots; JSONB for small lists. |
| 2026-12-13 | No two-step verification in Phase 1 (moved to Phase 2). No email server in Phase 1 locally; links are logged. |
| 2026-12-13 | Keep adopter and foster history for each dog (people, dates, durations, notes) but do not show it in the UI. |
| 2026-12-13 | Audit logging moved to Phase 2. |
| 2026-12-13 | Pet passport brought back into Phase 1, renamed "Health Card" (working name then, confirmed later; alternatives considered: Care Record, Dog Health Book). Reminders shown in the app only until an email or messaging service exists. |
| 2026-12-13 | Agent instructions live in AGENTS.md at the repo root; CLAUDE.md imports it. |
| 2026-12-13 | Java base package `org.dogworld` (`in` is a reserved word in Java). |
| 2026-12-13 | Auth: email + password; JWT access tokens (15 min) + rotating refresh tokens in HttpOnly cookie; stateless; Spring Session removed; Google sign-in later, optional. |
| 2026-12-15 | Legal help section added (FAQ plus contacts). No individual lawyer is listed without their recorded consent, and never ranked or rated (Bar Council Rule 36). The FAQ is marked "reviewed by a lawyer: pending" until one signs it off. |
| 2026-12-15 | Home vet (with vaccination at home) and home grooming sections added, as neutral A to Z lists in `place`; businesses only, prices as dated notes, every row "not yet checked". |
| 2026-12-15 | Questions page: 17 FAQs on rescue, sterilisation, feeding and neighbours, grouped by topic, each with sources and review state (lawyer pending; vet pending for medical ones). No question list for lawyers for now. |
| 2026-12-15 | NALSA 15100 is the primary contact on Legal help (a flag, not a rename). |
| 2026-12-15 | Rishi approved pushing ready work to `f-claude-code` (never main, no pull request, no force). Replaced the same day: work is committed directly to `main` (project instructions). |
| 2026-12-15 | The 12 migrations were folded into one, `V1__initial.sql`, since the app is not deployed anywhere. The made-up sample places, the old `dogworld.emergency.show-unverified` setting the unused `app_user.failed_logins` and `locked_until` columns and the unused `pgcrypto` extension are gone. From now on a change is a new migration (V2, V3 ...); an applied one is never edited. |
| 2026-12-15 | The `lower(city)` index for listings waits until the app is deployed and the data grows (Rishi). |
| 2026-12-15 | All work (build, tests, running and debugging the app, PostgreSQL, storage) happens in Claude's cloud environment, not on Rishi's machine, unless he says otherwise. |
| 2026-12-15 | IntelliJ run configurations live in `.run/` (build, run backend, UI or both, Flyway, tests, updates). `bootRun` and the Flyway tasks default to the development database on port 5433; `bootRun` reads the master key from `~/.dogworld/master-key` when it is not exported. |
| 2026-12-15 | UI first: every Phase 1 screen is built with sample data in `frontend/src/data/` for Rishi to review before the server side. Pages are grouped by need (Get help, Care for your dog, Street dogs, Give), and the home page has a hub per role (pet parent, rescuer, feeder, fosterer, activist), remembered on the device. |
| 2026-12-15 | The phone bottom bar is Home, First aid, Find a vet, Health Card, More (Health Card replaces Breeds, which moves under More), pending Rishi's review. Headings use Noto Sans narrowed (width axis) and heavy; icons from Lucide; maps from Leaflet, loaded only when a map is opened. |
| 2026-12-13 | The first OWNER is created from the settings `dogworld.bootstrap-owner-email` and `dogworld.bootstrap-owner-password` (encrypted), so no password is ever written to a log. |
| 2026-12-13 | Gradle build files in simple Groovy DSL, no Kotlin DSL; no wrapper; always the latest Gradle distribution, enforced by `minimumGradleVersion`. |
| 2026-12-13 | Tests check behaviour, not coverage (project rule 11). |
| 2026-12-13 | Unit tests use Mockito for the database, storage, files and other external dependencies; no real database in unit tests; optional integrationTest task for migrations. |
| 2026-12-13 | Sessions: "remember me" 30 days, otherwise 1 day and until the browser closes; every sign-in ends after 90 days. Every signed-in request checks that the sign-in is still active, so sign out, password change and reset take effect at once. |
| 2026-12-13 | No `.properties` or `.yml` files. All settings live in the table `dog_world_properties`, secrets encrypted with a master key given at start-up; loaded before Spring Boot configures anything. |
| 2026-12-13 | Email goes through SMTP (ZeptoMail later, Rishi registers). Off by default with `dogworld.email.enabled`. |
| 2026-12-13 | Roles: ADMIN manages USERs only. OWNER manages everyone except another OWNER and cannot demote one. Only an OWNER changes roles. |
| 2026-12-13 | Wrong passwords: growing delay per email and address; only an address is ever locked. Accounts are not locked. |
| 2026-12-13 | Emergency pages before the admin panel; all contacts come from the database and only checked ones are shown. |
| 2026-12-13 | "Health Card" is the final name. |
| 2026-12-13 | Colours and UI rules approved (Phase1.md, "Visual design"). |
| 2026-12-13 | Soft delete for everything; the app never hard-deletes. |
| 2026-12-13 | An OWNER is removed or deactivated only by a special technical request, done directly in the database. |
| 2026-12-13 | Weak passwords are recognised by pattern rules in the code; no downloaded password list. |
| 2026-12-13 | Emergency contacts found on the web are shown before they are checked, clearly marked, with their source. |
| 2026-12-24 | Server and UI are built in parallel for the Phase 1 build pass (UI sign-off no longer blocks server work). |
| 2026-12-24 | First aid guides waiting for a vet are hidden on a live site. A development setting, `dogworld.content.preview-in-review`, shows them marked "preview" for review. Publishing a first aid guide without a named vet is refused by the server. |
| 2026-12-24 | Search uses PostgreSQL full-text search (generated columns with GIN indexes), no separate search server. |
| 2026-12-24 | The map tile URL is a setting (`dogworld.map.tile-url`); the security policy allows only that host for images. Markers are styled by a CSS class, never inline styles. |
| 2026-12-24 | "Something wrong? Tell us" needs a signed-in account with a confirmed email, limited to 10 an hour, so the admin queue is not flooded. |
| 2026-12-24 | A person can download all their data and delete their own account (DPDP). Deleting anonymises the account row and marks their dogs deleted; an OWNER cannot delete itself from the site. |
| 2026-12-24 | Health Card records are one `dog` row per dog with the health record as JSON, not separate tables. |
| 2026-12-24 | Every content change is kept as a revision (`content_revision`, one table for all kinds). |
| 2026-12-24 | The current screens are the base for later work (Rishi approved); changes come as small fixes. Phone bottom bar stays Home, First aid, Find a vet, Health Card, More. |
| 2026-12-24 | First aid guides stay hidden from visitors until a vet has reviewed them; visitors see "waiting for a vet" and a link to Emergency. |
| 2026-12-24 | Vets review content in a shared document; an admin then enters the vet's name, registration number and review date. |
| 2026-12-24 | Admin add and edit forms for places, guides, foods and breeds were built together; the place form also sets exact map positions and adds feeding spots. |
| 2026-12-24 | The Support page lists rescue groups with their contacts, marked unverified, until donation links come in. |
| 2026-12-24 | The feeding spots page keeps "list coming" with the 1533 helpline and the law guide until the GBA list is in. |
| 2026-12-24 | Map tiles: OpenStreetMap for the quiet launch; switch to a tile provider before any publicity. |
| 2026-12-24 | Save buttons on guides, foods, breeds and places, with a Saved list on My account, in Phase 1. |
| 2026-12-24 | Photo uploads in Phase 1: Health Card photos only, on the server's own disk, made smaller and stripped of hidden data such as location. |
| 2026-12-24 | Emergency contacts and first aid work offline in Phase 1 (installable site); first aid only once a vet has reviewed it. |
| 2026-12-24 | Launch with the Indie dog-head logo; it can be replaced after launch. |
| 2026-12-24 | Launch waits until every content target in Phase1.md section 7 is met. |
| 2026-12-24 | Real dog photos from partner NGOs only with written permission recorded for each photo, credited to the NGO. |
| 2026-12-24 | Phase 2 languages: Hindi first, then Kannada. |

## 6. Architecture

**Modular monolith**: one Spring Boot application with clearly separated modules, packaged with the React build inside one executable jar.

- Runtime: Java 25 (LTS), virtual threads.
- Backend: Spring Boot (latest stable 4.x): Web MVC, Security with OAuth2 resource server (JWT), Data JPA, Validation, Actuator. Spring Modulith to enforce module boundaries.
- Database: PostgreSQL (latest stable), Flyway migrations in their own Gradle module. Few tables (project rule 7): similar things share a table with a `type` column, small nested lists live in JSONB. PostGIS for "nearest" queries (added when installed locally). Postgres full-text search, no Elasticsearch.
- Frontend: React + TypeScript + Vite, React Router, TanStack Query, Tailwind CSS, shadcn/ui (Radix), Lucide icons, Leaflet + OpenStreetMap, i18n from day one.
- Build: Gradle (simple Groovy DSL), multi-module: `db`, `backend`, `frontend`. No wrapper; always the latest Gradle distribution, enforced by `minimumGradleVersion`. `bootJar` bundles the frontend build into `static/`. One command gives one jar.
- Auth: email + password (Argon2id). Stateless: short-lived JWT access tokens (15 minutes, HS256, `Authorization: Bearer`) and rotating refresh tokens in an HttpOnly, SameSite=Strict cookie; only token hashes are stored. No server sessions. Google sign-in later, optional. Two-step (TOTP) in Phase 2.
- Jobs: Spring scheduling plus a database outbox; no extra infrastructure.
- Media: `MediaStorage` interface (`put`, `get`, `delete`, `signedUrl`); `LocalDiskStorage` now (folder outside the jar, e.g. `/var/dogworld/media`), `S3Storage` later. Random file names, type check by content, size caps, WebP resizing, EXIF location stripped, private folder for sensitive files, nightly backups.
- Money (Phase 3): integer paise, ledger entries, RazorPay webhooks as source of truth.
- Testing: JUnit 5 and Mockito (no real database in unit tests), an optional Testcontainers `integrationTest` for start-up, migrations and queries, Vitest, Playwright.
- Dependency updates: Gradle versions plugin (`dependencyUpdates`) and `npm outdated`, run every session (project rule 3).
- Ops (later, Ubuntu): systemd service behind Caddy or Nginx with automatic HTTPS; nightly database and media backups to off-site storage (encrypted).

Backend modules (packages): `accounts`, `knowledge`, `directory`, `streetdogs`, `support`, `shop`, `healthcard`, `admin`, `shared`; later `adoption`, `rescue`, `cases`, `cruelty`, `payments`.

## 7. Roles and access (RBAC)

Roles: **OWNER, ADMIN, USER**. One role per account. Sign-up creates USER.

- OWNER can manage anyone except another OWNER, and cannot demote another OWNER. Only Rishi for now; multiple OWNERs expected later. An OWNER may step down while another active OWNER remains.
- ADMIN manages USERs only: not an OWNER, not another ADMIN.
- Only an OWNER changes roles, including making another OWNER.
- The last active OWNER can never be disabled, deleted or demoted.
- Two-step verification (TOTP + backup codes) for OWNER and ADMIN: Phase 2.
- Audit log of every admin action: Phase 2.
- Delete means anonymise (DPDP erasure); content stays with an anonymous author.
- Users confirm they are 18 or older (avoids DPDP parental consent).
- Internally, roles map to permissions so new roles (NGO, vet, fosterer) can be added later.

## 8. Legal and compliance summary (India)

Confirm tax and legal points with a CA or lawyer before relying on them.

- **No entity needed** for: directory, knowledge base, law guide, feeding spots, affiliate links, links to NGOs' own donation pages, selling own goods via an individual or proprietor RazorPay account.
- **Entity needed** for: holding or pooling donations, tax-deductible receipts (Income-tax Act 2025: s.332 registration, s.354 approval, Form 114 receipts; formerly 12A/80G/10BE), foreign donations (FCRA: 3 years' existence), CSR (CSR-1, 3-year track record). A Section 8 company costs about 9,000-15,500 INR and needs two directors. FCRA/CSR clocks start only at incorporation.
- **Personal gift tax trap:** money from non-relatives above 50,000 INR a year is taxable to an individual. Never route donations through Rishi personally.
- **Shop:** affiliate links need no GST on goods. Dropshipping across states likely needs GST from the first sale (verify). A marketplace needs GST from day one, TCS, GSTR-8, s.194-O TDS, seller vetting, and RazorPay Route eligibility. E-Commerce (Amendment) Rules 2026 take effect 1 Jan 2027. Dog food is 18% GST, outside FSSAI; Legal Metrology labelling applies.
- **Street dogs:** Supreme Court (SMWP (C) 5/2025): 22 Aug 2025 order allows feeding only at designated spots; 7 Nov 2025 removes dogs from institutional premises; 19 May 2026 judgment confirms, allows euthanasia of rabid or dangerous dogs after vet assessment, raises caregiver liability, and has High Courts monitor. GBA named about 450 feeding centres on 14 Feb 2026. ABC Rules 2023: only AWBI-recognised organisations sterilise; RWAs must arrange feeding spots, not ban feeding. Killing or maiming an animal: BNS s.325 (up to 5 years, cognizable).
- **Publishing cruelty reports:** verify first, never name or identify private individuals, cite FIR or official records, ward-level locations only.
- **IT Rules 2021 (as amended 2026):** terms, privacy policy, named Grievance Officer (Rishi); acknowledge complaints quickly and resolve within the required period; take content down within 3 hours of a lawful order; keep removed content 180 days.
- **DPDP Act 2023 and Rules 2025:** most duties from 13 May 2027: notice, consent, security safeguards, 1-year log retention, breach notice to users and a 72-hour report to the Board, erasure, answering requests within 90 days. No small-entity exemption. Adults-only accounts.
- **Medical content:** original writing (PDSA, ASPCA, Merck are copyrighted; link, don't copy), vet name and registration number shown, review date, disclaimer on every page. India has no animal poison helpline.

## 9. Trust and safety

- Verification tiers (later phases): member (email), verified individual (ID, masked), verified organisation (registration, tax status, bank proof), verified partner (vets, ambulances, transporters). Badges expire yearly.
- Directory entries carry "verified by", method and date; re-verify every 90 days.
- Donation cases (Phase 2+): vet estimate required, moderator approval, updates every 14 days, closure report, duplicate photo detection.
- Cruelty reports (Phase 2+): private until verified, graphic media blurred, no accused faces or addresses public, reporter identity hidden publicly.
- Moderation through admin queues; every action audited (audit log from Phase 2).

## 10. Hosting and running costs (for later deployment)

Recommended once ready (about 3,400-3,600 INR a month incl. GST):
- DigitalOcean Bangalore 2 vCPU / 4 GB / 80 GB with weekly backups (about 3,160 INR). Upgrade when needed.
- Cloudflare DNS and CDN (free); Cloudflare R2 for encrypted off-site backups (10 GB free).
- Email: Zoho ZeptoMail (first 10,000 free).
- Maps: Leaflet + OpenStreetMap tiles; nearest search in SQL.
- WhatsApp OTP via Meta Cloud API (Phase 2) at about 0.12-0.15 INR per code. Skip SMS OTP (DLT registration about 5,900 INR a year).
- Note: WhatsApp accounts in India must move to INR billing by 31 Dec 2026.
- Domain: buy when deploying (.in about 700-1,000 INR a year, estimate).

## 11. Bengaluru directory starting points (verify each before publishing)

- CUPA units (cupabangalore.org/contact): Trauma and Rescue Centre at Hebbal Vet College (10 am-5 pm), Small Animal Specialty Hospital R.T. Nagar (9 am-11 pm), adoption centre, spay-neuter centre.
- Cessna Lifeline Veterinary Hospital, Domlur: confirmed 24x7 on its own site.
- CARE (Charlie's Animal Rescue Centre), Yelahanka: phone numbers on its site conflict; confirm.
- Voice of Stray Dogs, Praana Animal Foundation (ambulance), Karuna, PFA Bangalore: confirm status and contacts.
- 1533 BBMP community animal helpline: confirm it still runs under GBA. 1962 is a livestock service, not a pet ambulance.
- About 11 other "24/7" hospitals named in a 2024 Citizen Matters list: confirm each on its own site.

## 12. Working agreement

- Stages: ideation (done), design (done), planning (done), implementation (in progress), testing, deployment.
- `Plan.md` and `Phase1.md` are the source of truth. Update them as work happens; record decisions in section 5.
- `AGENTS.md` (root) holds instructions for AI coding agents; `CLAUDE.md` imports it so Claude Code reads the same rules.
- Rishi works locally on WolferHQ; the app must run fully on his machine before any deployment.
