-- Dog World database: every table and the first data, in one file.
-- The app is not deployed anywhere yet, so the earlier migrations were folded into this one (2026-12-15).
-- From now on, never edit this file once it has run on a real database: add V2, V3 and so on.
--
-- Project rules that shape the tables:
--   * Few tables. Similar things share a table with a type or kind column; small lists live in JSONB.
--   * Soft delete only. Every table has deleted_at and deleted_by; the app never removes a row.
--     Unique indexes leave deleted rows out, so a deleted row never blocks a new one.
--   * Times are timestamptz (UTC); the site shows Indian time.
--
-- Contents:
--   1. Extension
--   2. Accounts: app_user, user_token
--   3. Settings: dog_world_properties
--   4. Listings: place (vets, rescue groups, helplines, legal aid, home vets, groomers ...)
--   5. Articles: article (legal FAQ, general FAQ; first aid and law guides later)
--   6. Settings rows
--   7. Listings found on the web (none checked yet)
--   8. FAQ answers

-- 1. Extension ----------------------------------------------------------------------------------------------

-- Case-insensitive text, for email addresses.
CREATE EXTENSION IF NOT EXISTS citext;

-- 2. Accounts -----------------------------------------------------------------------------------------------

CREATE TABLE app_user (
    id                     bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email                  citext      NOT NULL,
    password_hash          text        NOT NULL,
    display_name           text        NOT NULL,
    role                   text        NOT NULL CHECK (role IN ('OWNER', 'ADMIN', 'USER')),
    status                 text        NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'DISABLED', 'DELETED')),
    -- Raised to make every access token issued earlier stop working on admin calls.
    token_version          integer     NOT NULL DEFAULT 0,
    email_verified_at      timestamptz,
    adult_confirmed_at     timestamptz,
    -- Which privacy notice the user accepted, and when.
    privacy_notice_version text,
    privacy_accepted_at    timestamptz,
    saved_items            jsonb       NOT NULL DEFAULT '[]',
    last_login_at          timestamptz,
    created_at             timestamptz NOT NULL DEFAULT now(),
    -- Removing or deactivating an OWNER is done in the database only, see docs/Phase1.md.
    deleted_at             timestamptz,
    deleted_by             bigint REFERENCES app_user (id)
);

CREATE UNIQUE INDEX app_user_email_idx ON app_user (email) WHERE deleted_at IS NULL;

-- One-time and refresh tokens. Only a SHA-256 hash of each token is stored.
CREATE TABLE user_token (
    id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id            bigint      NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    purpose            text        NOT NULL CHECK (purpose IN ('VERIFY_EMAIL', 'RESET_PASSWORD', 'REFRESH')),
    token_hash         text        NOT NULL UNIQUE,
    expires_at         timestamptz NOT NULL,
    used_at            timestamptz,
    -- REFRESH only: tokens that replaced one another share a family.
    family_id          uuid,
    remember_me        boolean     NOT NULL DEFAULT false,
    -- REFRESH only: what the "signed-in devices" list shows.
    user_agent         text,
    ip                 text,
    session_started_at timestamptz,
    created_at         timestamptz NOT NULL DEFAULT now(),
    deleted_at         timestamptz,
    deleted_by         bigint REFERENCES app_user (id)
);

-- Deleted tokens pile up, so the indexes used on every request leave them out.
CREATE INDEX user_token_user_idx ON user_token (user_id) WHERE deleted_at IS NULL;
CREATE INDEX user_token_family_idx ON user_token (family_id) WHERE deleted_at IS NULL;
CREATE INDEX user_token_expires_idx ON user_token (expires_at) WHERE deleted_at IS NULL;

-- 3. Settings -----------------------------------------------------------------------------------------------

-- Every setting of the app. It is read before Spring Boot starts (org.dogworld.config).
-- NULL means "not set". Secrets are stored encrypted and are never written in this file.
-- To change one: java -jar dogworld.jar settings set NAME [--encrypt], then restart.
-- A new setting needs a new migration that adds its row.
CREATE TABLE dog_world_properties (
    prop_key    text        PRIMARY KEY,
    prop_value  text,
    encrypted   boolean     NOT NULL DEFAULT false,
    description text        NOT NULL DEFAULT '',
    updated_at  timestamptz NOT NULL DEFAULT now(),
    deleted_at  timestamptz,
    deleted_by  bigint REFERENCES app_user (id)
);

-- 4. Listings -----------------------------------------------------------------------------------------------

-- Vets, rescue groups, ambulances, shelters, helplines, legal aid, home vets and groomers: one table with a type.
CREATE TABLE place (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    type          text             NOT NULL,
    slug          text             NOT NULL,
    name          text             NOT NULL,
    status        text             NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    -- Empty for a number that works everywhere.
    city          text,
    area          text,
    ward          text,
    address       text,
    latitude      double precision CHECK (latitude BETWEEN -90 AND 90),
    longitude     double precision CHECK (longitude BETWEEN -180 AND 180),
    phones        text[]           NOT NULL DEFAULT '{}',
    whatsapp      text,
    website       text,
    -- {"mon": [["09:00", "21:00"]], ...} in Indian time
    hours         jsonb            NOT NULL DEFAULT '{}',
    is_24x7       boolean          NOT NULL DEFAULT false,
    -- note, source_url, source_date and other facts that depend on the type
    details       jsonb            NOT NULL DEFAULT '{}',
    verified      boolean          NOT NULL DEFAULT false,
    verified_at   timestamptz,
    verified_by   text,
    verify_method text,
    created_at    timestamptz      NOT NULL DEFAULT now(),
    updated_at    timestamptz      NOT NULL DEFAULT now(),
    deleted_at    timestamptz,
    deleted_by    bigint REFERENCES app_user (id),
    CHECK (NOT verified OR (verified_at IS NOT NULL AND verified_by IS NOT NULL)),
    CONSTRAINT place_type_check CHECK (type IN
        ('HOSPITAL', 'CLINIC', 'RESCUE', 'AMBULANCE', 'SHELTER', 'HELPLINE', 'NGO', 'FEEDING_SPOT',
         'LEGAL_AID', 'LAWYER', 'GROOMER', 'HOME_VET')),
    -- A person (not a business) may be listed only after they agreed, and the date is kept.
    CONSTRAINT person_consent CHECK (
        status <> 'PUBLISHED'
        OR ((type <> 'LAWYER' AND coalesce(details ->> 'individual', 'false') <> 'true')
            OR details ->> 'consent_given_at' IS NOT NULL)),
    -- Lawyers also need their enrolment number: Bar Council Rule 36 bans advocates from soliciting work.
    CONSTRAINT lawyer_enrolment CHECK (
        type <> 'LAWYER' OR status <> 'PUBLISHED' OR details ->> 'enrolment_no' IS NOT NULL)
);

CREATE UNIQUE INDEX place_slug_idx ON place (slug) WHERE deleted_at IS NULL;
CREATE INDEX place_type_city_idx ON place (type, city) WHERE status = 'PUBLISHED';

-- 5. Articles -----------------------------------------------------------------------------------------------

-- The legal FAQ and the general FAQ now; first aid and law guides later (the same table, a kind column).
CREATE TABLE article (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kind          text        NOT NULL CHECK (kind IN ('FIRST_AID', 'LAW_GUIDE', 'GENERAL', 'LEGAL_FAQ', 'FAQ')),
    -- General FAQs only: the group it is shown in.
    topic         text        CHECK (topic IN ('RESCUE', 'STERILISATION', 'FEEDING', 'NEIGHBOURS')),
    slug          text        NOT NULL,
    title         text        NOT NULL,
    summary       text        NOT NULL DEFAULT '',
    -- Plain paragraphs separated by a blank line.
    body_md       text        NOT NULL,
    status        text        NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'IN_REVIEW', 'PUBLISHED', 'ARCHIVED')),
    -- Order on the page.
    position      integer     NOT NULL DEFAULT 0,
    locale        text        NOT NULL DEFAULT 'en',
    -- Medical answers show "vet review pending" until a vet has signed them off.
    needs_vet     boolean     NOT NULL DEFAULT false,
    -- Who signed it off: {"name": ..., "registration_no": ...}. Empty until a vet or lawyer has done it.
    reviewer      jsonb       NOT NULL DEFAULT '{}',
    reviewed_at   date,
    -- When we last compared it with its sources.
    last_reviewed date        NOT NULL,
    -- [{"url": ..., "title": ..., "date": "2026-12-15"}]
    sources       jsonb       NOT NULL DEFAULT '[]',
    created_at    timestamptz NOT NULL DEFAULT now(),
    updated_at    timestamptz NOT NULL DEFAULT now(),
    deleted_at    timestamptz,
    deleted_by    bigint REFERENCES app_user (id),
    -- Medical advice goes live only with a named vet and a date.
    CHECK (kind <> 'FIRST_AID' OR status <> 'PUBLISHED' OR (reviewer <> '{}' AND reviewed_at IS NOT NULL))
);

-- Slugs only need to be unique inside a kind, so the topic is not part of the index.
CREATE UNIQUE INDEX article_slug_idx ON article (kind, slug, locale) WHERE deleted_at IS NULL;
CREATE INDEX article_kind_idx ON article (kind, position) WHERE deleted_at IS NULL AND status = 'PUBLISHED';

-- 6. Settings rows ------------------------------------------------------------------------------------------

INSERT INTO dog_world_properties (prop_key, prop_value, encrypted, description) VALUES
    ('spring.application.name', 'dogworld', false, 'Name of the app in logs'),
    ('spring.threads.virtual.enabled', 'true', false, 'Use Java virtual threads'),
    ('spring.jpa.open-in-view', 'false', false, 'Keep database work inside the services'),
    ('spring.jpa.hibernate.ddl-auto', 'validate', false, 'Only Flyway changes the tables'),
    ('spring.mvc.problemdetails.enabled', 'true', false, 'Errors as problem+json'),
    ('spring.datasource.hikari.maximum-pool-size', '10', false, 'Most database connections'),
    ('spring.datasource.hikari.minimum-idle', '2', false, 'Connections kept ready'),
    ('spring.datasource.hikari.connection-timeout', '10000', false, 'Milliseconds to wait for a connection'),
    ('server.port', '8080', false, 'Port of the web server'),
    ('server.address', '127.0.0.1', false, 'Only this computer; Caddy or Nginx faces the internet'),
    ('server.compression.enabled', 'true', false, 'Compress replies'),
    ('server.forward-headers-strategy', 'native', false, 'Trust the client address sent by the local proxy'),
    ('logging.level.root', 'INFO', false, 'Log level'),
    ('logging.level.org.dogworld', 'INFO', false, 'Log level of this app'),
    ('management.health.mail.enabled', 'false', false, 'A mail outage does not make the app unhealthy'),

    ('dogworld.public-url', 'http://localhost:8080', false, 'Address used in links sent by email'),
    ('dogworld.privacy-notice-version', '2026-12-13-draft', false, 'Recorded when someone signs up'),
    ('dogworld.media-dir', 'media', false, 'Folder for uploaded files (not used yet)'),
    ('dogworld.bootstrap-owner-email', NULL, false, 'First OWNER, created at startup while there is none'),
    ('dogworld.bootstrap-owner-password', NULL, true, 'Its password, 10 characters or more. Empty it afterwards'),

    ('dogworld.jwt.secret', NULL, true, 'Signs access tokens. Made on the first start'),
    ('dogworld.jwt.issuer', 'dogworld', false, 'Who issued the token'),
    ('dogworld.jwt.access-ttl', '15m', false, 'How long an access token works'),
    ('dogworld.jwt.refresh-ttl', '30d', false, 'Sign-in length with "remember me"'),
    ('dogworld.jwt.short-refresh-ttl', '1d', false, 'Sign-in length without it'),
    ('dogworld.jwt.max-session', '90d', false, 'Every sign-in ends after this'),
    ('dogworld.jwt.secure-cookie', 'true', false, 'Send the cookie over HTTPS only. false for plain http development'),

    ('dogworld.sign-in.free-attempts', '3', false, 'Wrong passwords (per email and address) before delays start'),
    ('dogworld.sign-in.first-delay', '1s', false, 'First delay; it doubles with each further failure'),
    ('dogworld.sign-in.longest-delay', '15m', false, 'The delay never grows past this'),
    ('dogworld.sign-in.address-failures', '20', false, 'Wrong passwords from one address before it is locked'),
    ('dogworld.sign-in.address-lock', '15m', false, 'Counting window and lock time for one address'),

    ('dogworld.rate-limit.signup-ip', '10/1m', false, 'Attempts/time from one address'),
    ('dogworld.rate-limit.signup-email', '3/15m', false, 'Sign-ups for one email'),
    ('dogworld.rate-limit.signin-ip', '10/1m', false, 'Sign-in attempts from one address'),
    ('dogworld.rate-limit.refresh-ip', '60/1m', false, 'Token renewals from one address'),
    ('dogworld.rate-limit.verify-ip', '10/1m', false, 'Verification links from one address'),
    ('dogworld.rate-limit.reset-request-ip', '10/1m', false, 'Reset requests from one address'),
    ('dogworld.rate-limit.reset-request-email', '3/15m', false, 'Reset mails to one email'),
    ('dogworld.rate-limit.reset-ip', '10/1m', false, 'Password resets from one address'),
    ('dogworld.rate-limit.password-user', '5/15m', false, 'Password changes by one user'),
    ('dogworld.rate-limit.resend-user', '3/15m', false, 'Verification mails asked for by one user'),

    ('dogworld.email.enabled', 'false', false, 'Send real email. false sends nothing'),
    ('dogworld.email.log-links', 'false', false, 'Development only: while email is off, write links to the log'),
    ('dogworld.email.from', NULL, false, 'Sender address'),
    ('spring.mail.host', NULL, false, 'SMTP server. ZeptoMail: smtp.zeptomail.in (India) or smtp.zeptomail.com'),
    ('spring.mail.port', NULL, false, 'SMTP port. ZeptoMail and most others: 587'),
    ('spring.mail.username', NULL, false, 'SMTP user. ZeptoMail: emailapikey'),
    ('spring.mail.password', NULL, true, 'SMTP password. ZeptoMail: the send-mail token'),
    ('spring.mail.properties.mail.smtp.auth', 'true', false, 'Sign in to the SMTP server'),
    ('spring.mail.properties.mail.smtp.starttls.enable', 'true', false, 'Encrypt the connection'),
    ('spring.mail.properties.mail.smtp.starttls.required', 'true', false, 'Refuse to send unencrypted'),
    ('spring.mail.properties.mail.smtp.connectiontimeout', '10000', false, 'Milliseconds'),
    ('spring.mail.properties.mail.smtp.timeout', '10000', false, 'Milliseconds'),
    ('spring.mail.properties.mail.smtp.writetimeout', '10000', false, 'Milliseconds');

-- 7. Listings found on the web ------------------------------------------------------------------------------

-- Found on the web on 2026-12-13 (emergency) and 2026-12-15 (legal help, home vets, grooming), so Rishi can
-- check them. NONE is verified: the site says so beside each one. Where each number came from, and when, is in
-- details (source_url, source_date). No lawyer or other person is listed: a person is added only with their
-- consent (the person_consent check above). Rows with status DRAFT are hidden until their number is confirmed.
-- On Legal help, NALSA's national helpline is shown first in colour ("primary" in details).

-- Public government numbers.
INSERT INTO place (type, slug, name, status, city, phones, is_24x7, details) VALUES
    ('HELPLINE', 'karnataka-1962', 'Karnataka animal health helpline (mobile vet units)', 'PUBLISHED', NULL,
     '{1962}', false,
     '{"note": "State service for mobile veterinary care. Mostly used for farm animals; ask whether they can attend your case.",
       "source_url": "https://dogwithblog.in/bangalore-animal-helpline/", "source_date": "2026-09-30"}'),
    ('HELPLINE', 'gba-1533', 'BBMP / GBA community animal helpline', 'PUBLISHED', 'Bengaluru',
     '{1533}', false,
     '{"note": "Street animals: injury, sterilisation, bites, cruelty, trouble for feeders.",
       "source_url": "https://dogwithblog.in/bangalore-animal-helpline/", "source_date": "2026-09-30"}'),
    ('HELPLINE', 'india-112', 'National emergency number (police)', 'PUBLISHED', NULL,
     '{112}', true,
     '{"note": "For cruelty to an animal happening now, or if a person is in danger.",
       "source_url": "https://dogwithblog.in/bangalore-animal-helpline/", "source_date": "2026-09-30"}');

-- Emergency: helplines, rescue groups, ambulances and hospitals.
INSERT INTO place (type, slug, name, status, city, area, address, phones, whatsapp, website, hours, is_24x7, details)
VALUES
    ('HELPLINE', 'gba-call-centre', 'Greater Bengaluru Authority 24/7 call centre', 'PUBLISHED', 'Bengaluru', NULL, NULL, '{"080-22660000"}', NULL, NULL, '{}', true, '{"source_url": "https://dogwithblog.in/bangalore-animal-helpline/", "source_date": "2026-09-30", "note": "Civic complaints, including about street animals."}'),
    ('HELPLINE', 'bbmp-rabies', 'BBMP rabies helpline', 'PUBLISHED', 'Bengaluru', NULL, NULL, '{"6364893322"}', NULL, NULL, '{}', false, '{"source_url": "https://dogwithblog.in/bangalore-animal-helpline/", "source_date": "2026-09-30", "note": "Dog bites and suspected rabies."}'),
    ('HELPLINE', 'cupa-televet', 'CUPA Televet (paid phone advice)', 'PUBLISHED', 'Bengaluru', NULL, NULL, '{"+91 97401 82505"}', NULL, 'https://cupabangalore.org', '{}', false, '{"source_url": "https://cupabangalore.org/contact", "source_date": "2026-12-13", "note": "Paid advice on pet health by phone."}'),
    ('HOSPITAL', 'govt-vet-queens-road', 'Government Veterinary Hospital, Queen''s Road', 'PUBLISHED', 'Bengaluru', 'Queen''s Road', NULL, '{"080-22260211"}', NULL, NULL, '{}', false, '{"source_url": "https://dogwithblog.in/bangalore-animal-helpline/", "source_date": "2026-09-30", "note": "Government hospital."}'),
    ('HOSPITAL', 'vet-college-hebbal', 'Veterinary College Hospital, Hebbal', 'PUBLISHED', 'Bengaluru', 'Hebbal', NULL, '{"080-23412556"}', NULL, NULL, '{}', false, '{"source_url": "https://dogwithblog.in/bangalore-animal-helpline/", "source_date": "2026-09-30", "note": "Another directory lists a different number and morning hours only. Call first."}'),
    ('HOSPITAL', 'cupa-rt-nagar', 'CUPA Small Animal Specialty Hospital', 'PUBLISHED', 'Bengaluru', 'R.T. Nagar', '159 Vinayak Mansion, 8th Cross, HMT Layout, R.T. Nagar, Bengaluru 560032', '{"+91 91088 55888","080-22947312","080-22947313"}', NULL, 'https://cupabangalore.org', '{"mon": [["09:00", "23:00"]], "tue": [["09:00", "23:00"]], "wed": [["09:00", "23:00"]], "thu": [["09:00", "23:00"]], "fri": [["09:00", "23:00"]], "sat": [["09:00", "23:00"]], "sun": [["09:00", "23:00"]]}', false, '{"source_url": "https://cupabangalore.org/contact", "source_date": "2026-12-13"}'),
    ('RESCUE', 'cupa-rescue-hebbal', 'CUPA Trauma and Rescue Centre', 'PUBLISHED', 'Bengaluru', 'Hebbal', 'KVAFSU Veterinary College Campus, Bellary Road, Hebbal, Bengaluru 560024', '{"+91 98454 25678","080-22947301"}', NULL, 'https://cupabangalore.org', '{"mon": [["10:00", "17:00"]], "tue": [["10:00", "17:00"]], "wed": [["10:00", "17:00"]], "thu": [["10:00", "17:00"]], "fri": [["10:00", "17:00"]], "sat": [["10:00", "17:00"]], "sun": [["10:00", "17:00"]]}', false, '{"source_url": "https://cupabangalore.org/contact", "source_date": "2026-12-13"}'),
    ('RESCUE', 'charlies-care', 'Charlie''s Animal Rescue Centre (CARE)', 'PUBLISHED', 'Bengaluru', 'Yelahanka', 'Survey No. 124, Mitteganahalli Cross, Kogilu, Yelahanka, Bengaluru 560064', '{"+91 90359 99372"}', NULL, NULL, '{"mon": [["11:00", "16:00"]], "tue": [["11:00", "16:00"]], "wed": [["11:00", "16:00"]], "thu": [["11:00", "16:00"]], "fri": [["11:00", "16:00"]], "sat": [["11:00", "16:00"]], "sun": [["11:00", "15:00"]]}', false, '{"source_url": "https://dogwithblog.in/bangalore-animal-helpline/", "source_date": "2026-09-30"}'),
    ('RESCUE', 'vosd', 'VOSD (Voice of Stray Dogs)', 'PUBLISHED', 'Bengaluru', 'Indiranagar', 'A 506, Tower A, Carlton Towers, 1 HAL Airport Road, Bengaluru 560008', '{"+91 97597 50660"}', '+91 97597 50660', 'https://www.vosd.in', '{}', false, '{"source_url": "https://www.vosd.in", "source_date": "2026-12-13", "note": "The number on their website, for WhatsApp. Another list gives 080 4074 1410 and info@strays.in."}'),
    ('AMBULANCE', 'praana', 'Praana Animal Foundation ambulance', 'PUBLISHED', 'Bengaluru', 'Brookfield, Whitefield', NULL, '{"+91 91088 19998"}', NULL, NULL, '{}', true, '{"source_url": "https://x.com/praanafdn/status/1688879368846692353", "source_date": "2023-08-08", "note": "Reported as a 24/7 ambulance for injured animals."}'),
    ('RESCUE', 'pfa-kengeri', 'People For Animals (PFA) Bangalore', 'PUBLISHED', 'Bengaluru', 'Kengeri', '67 Uttarahalli Main Road, Kengeri, Bengaluru 560060', '{"080-28611986","080-28612767","+91 99000 25370","+91 99803 39880"}', NULL, NULL, '{}', false, '{"source_url": "https://dogwithblog.in/bangalore-animal-helpline/", "source_date": "2026-09-30", "note": "Mainly wildlife and birds. They say they are not authorised to rescue dogs or other domestic animals."}'),
    ('RESCUE', 'friends-for-animals', 'Friends for Animals Trust', 'PUBLISHED', 'Bengaluru', NULL, NULL, '{"+91 81476 20003"}', NULL, NULL, '{}', false, '{"source_url": "https://dogwithblog.in/bangalore-animal-helpline/", "source_date": "2026-09-30", "note": "The source itself lists this number as not yet verified."}'),
    ('RESCUE', 'karuna', 'Karuna Animal Welfare Association of Karnataka', 'PUBLISHED', 'Bengaluru', 'Hebbal', 'Veterinary College Campus, Hebbal, Bengaluru 560024', '{"+91 82771 00200","080-23411181"}', NULL, NULL, '{}', false, '{"source_url": "https://dogwithblog.in/bangalore-animal-helpline/", "source_date": "2026-09-30"}'),
    ('RESCUE', 'cartman', 'CARTMAN Society', 'PUBLISHED', 'Bengaluru', 'Koramangala', 'CA-18, 17th D Main, 6th Block, Koramangala, Bengaluru 560095', '{"+91 91088 05001"}', NULL, NULL, '{"mon": [["08:30", "20:30"]], "tue": [["08:30", "20:30"]], "wed": [["08:30", "20:30"]], "thu": [["08:30", "20:30"]], "fri": [["08:30", "20:30"]], "sat": [["08:30", "20:30"]], "sun": [["08:30", "20:30"]]}', false, '{"source_url": "https://dogwithblog.in/bangalore-animal-helpline/", "source_date": "2026-09-30", "note": "Email cahbangalore@gmail.com."}'),
    ('RESCUE', 'alai', 'ALAI Emergency Rescue', 'PUBLISHED', 'Bengaluru', 'Hennur Cross', NULL, '{"+91 97392 88282"}', NULL, NULL, '{"mon": [["09:30", "16:00"]], "tue": [["09:30", "16:00"]], "wed": [["09:30", "16:00"]], "thu": [["09:30", "16:00"]], "fri": [["09:30", "16:00"]], "sat": [["09:30", "16:00"]], "sun": [["09:30", "16:00"]]}', false, '{"source_url": "https://dogwithblog.in/bangalore-animal-helpline/", "source_date": "2026-09-30", "note": "Email info.alairescue@gmail.com."}'),
    ('RESCUE', 'lets-live-together', 'Let''s Live Together', 'PUBLISHED', 'Bengaluru', 'Sahakar Nagar', NULL, '{"+91 99864 13916"}', NULL, NULL, '{}', false, '{"source_url": "https://dogwithblog.in/bangalore-animal-helpline/", "source_date": "2026-09-30"}'),
    ('RESCUE', 'mylos-rescue', 'Mylos Rescue', 'PUBLISHED', 'Bengaluru', 'Begur', NULL, '{"+91 96325 33644"}', NULL, NULL, '{}', false, '{"source_url": "https://dogwithblog.in/bangalore-animal-helpline/", "source_date": "2026-09-30"}'),
    ('RESCUE', 'krupa', 'KRUPA Loving Animals', 'PUBLISHED', 'Bengaluru', 'Kengeri Satellite Town', '16, 7th Main Road, Subash Nagar, Kengeri Satellite Town, Bengaluru 560060', '{"+91 98805 63690"}', NULL, NULL, '{"mon": [["11:00", "17:00"]], "tue": [["11:00", "17:00"]], "wed": [["11:00", "17:00"]], "thu": [["11:00", "17:00"]], "fri": [["11:00", "17:00"]], "sat": [["11:00", "17:00"]]}', false, '{"source_url": "https://dogwithblog.in/bangalore-animal-helpline/", "source_date": "2026-09-30"}'),
    ('HOSPITAL', 'cessna-domlur', 'Cessna Lifeline Veterinary Hospital', 'PUBLISHED', 'Bengaluru', 'Domlur', '148 KGA Road, Amarjyoti Layout, Domlur, Bengaluru 560071', '{"+91 76763 65365"}', NULL, 'https://cessnalifeline.com', '{}', true, '{"source_url": "https://cessnalifeline.com", "source_date": "2026-12-13"}'),
    ('HOSPITAL', 'renee-jp-nagar', 'Renee Vet Hospital', 'PUBLISHED', 'Bengaluru', 'J.P. Nagar 8th Phase', '30-31 B K Circle, Kothnur Main Road, J.P. Nagar 8th Phase, Bengaluru 560076', '{"+91 74067 34689","+91 99720 36524"}', NULL, 'https://www.reneevet.com/', '{}', true, '{"source_url": "https://www.reneevet.com/", "source_date": "2026-12-13"}'),
    ('HOSPITAL', 'jeeva-jp-nagar', 'Jeeva Pet Hospital', 'PUBLISHED', 'Bengaluru', 'J.P. Nagar', '1360, 9th Cross Road, 1st Phase, J.P. Nagar, Bengaluru 560078', '{"080 4268 7782"}', NULL, 'https://www.jeevapethospital.in', '{}', true, '{"source_url": "https://www.jeevapethospital.in/contact", "source_date": "2026-12-13"}'),
    ('HOSPITAL', 'sanchu-koramangala', 'Sanchu Animal Hospital', 'PUBLISHED', 'Bengaluru', 'Koramangala', '642, 80 Feet Road, 4th Block, Koramangala, Bengaluru 560034', '{"+91 78258 81528"}', NULL, NULL, '{}', true, '{"source_url": "https://hachi.dog/listing/sanchu-animal-hospital-24x7-koramangala-bangalore/", "source_date": "2026-12-13"}'),
    ('HOSPITAL', 'papas-lifeline', 'Papa''s LifeLine Veterinary Hospital', 'PUBLISHED', 'Bengaluru', 'Jayanagar', '40th Cross, 18th Main Road, 4th T Block East, Jayanagar, Bengaluru 560041', '{"+91 73494 50915"}', NULL, NULL, '{}', true, '{"source_url": "https://furfam.club/blog/24-hour-emergency-vets-bangalore/", "source_date": "2026-11-19", "note": "An older list gives 080 4215 0630."}'),
    ('HOSPITAL', 'lucky-paws', 'Lucky Paws Veterinary Hospital', 'PUBLISHED', 'Bengaluru', 'Electronic City', '294 S4 Square, Neeladri Road, Electronic City Phase 1, Bengaluru 560100', '{"+91 77955 21938"}', NULL, NULL, '{}', true, '{"source_url": "https://mylopaws.com/vet-hospitals-bangalore-by-area/", "source_date": "2026-10-27"}'),
    ('HOSPITAL', 'advitha', 'Advitha Pet Hospital', 'PUBLISHED', 'Bengaluru', 'Electronic City', '90 Hewlett Packard Avenue, Konappana Agrahara, Electronic City Phase 1, Bengaluru 560100', '{"+91 81235 87661"}', NULL, NULL, '{}', true, '{"source_url": "https://mylopaws.com/vet-hospitals-bangalore-by-area/", "source_date": "2026-10-27"}'),
    ('HOSPITAL', 'sudheeksha', 'Sudheeksha Pet Clinic', 'PUBLISHED', 'Bengaluru', 'Yelahanka New Town', NULL, '{"+91 91872 08545","+91 91483 94447"}', NULL, NULL, '{}', true, '{"source_url": "https://furfam.club/blog/24-hour-emergency-vets-bangalore/", "source_date": "2026-11-19", "note": "An older list gives 080 4890 8032."}'),
    ('HOSPITAL', 'rmv-clinic', 'RMV Multi-Speciality Veterinary Clinic', 'PUBLISHED', 'Bengaluru', 'New BEL Road', NULL, '{"+91 97398 00026"}', NULL, NULL, '{}', true, '{"source_url": "https://www.justdial.com/Bangalore/24-Hours-Pet-Clinics-in-New-Bel-Road/nct-12046588", "source_date": "2026-12-13", "note": "Listings disagree on the address. Call first."}'),
    ('HOSPITAL', 'bangalore-pet-hospital', 'Bangalore Pet Hospital', 'PUBLISHED', 'Bengaluru', 'Whitefield', 'Varthur Main Road, Siddapura, Whitefield, Bengaluru 560066', '{"+91 72597 82425"}', NULL, NULL, '{}', true, '{"source_url": "https://mylopaws.com/vet-hospitals-bangalore-by-area/", "source_date": "2026-10-27"}'),
    ('HOSPITAL', 'dr-santa', 'Zigly 24x7 Pet Hospital (Dr. Santa Animal Healthcare)', 'PUBLISHED', 'Bengaluru', 'Whitefield', 'Hope Farm, Vishnuvardhan Road, Pattandur Agrahara, Whitefield, Bengaluru 560066', '{"+91 80 7126 5284"}', NULL, NULL, '{}', true, '{"source_url": "https://furfam.club/blog/24-hour-emergency-vets-bangalore/", "source_date": "2026-11-19", "note": "An older list gives 091647 94750."}'),
    ('HOSPITAL', 'neha-yelahanka', 'Neha Speciality Veterinary Hospital', 'DRAFT', 'Bengaluru', 'Yelahanka', NULL, '{"098441 03321"}', NULL, NULL, '{}', true, '{"source_url": "https://citizenmatters.in/wp-content/uploads/2024/10/Veterinary-hospitals-in-Bengaluru-open-247.pdf", "source_date": "2024-10-01", "note": "Source could not be opened. Confirm the number before publishing."}');

-- Legal help, home vets and grooming.
INSERT INTO place (type, slug, name, status, city, area, address, phones, whatsapp, website, details)
VALUES
    ('LEGAL_AID', 'nalsa-15100', 'NALSA free legal aid helpline', 'PUBLISHED', NULL, NULL, NULL, '{"15100"}', NULL, NULL, '{"source_url": "https://karnataka.nalsa.gov.in/contact-us/", "source_date": "2026-03-09", "note": "National Legal Services Authority. Free legal aid is for people who qualify: ask what you need to show.", "primary": "true"}'),
    ('LEGAL_AID', 'kslsa', 'Karnataka State Legal Services Authority', 'PUBLISHED', 'Bengaluru', 'Bengaluru', '1st Floor, Nyaya Degula Building, H. Siddaiah Road, Bengaluru 560027', '{"080-22111730"}', NULL, NULL, '{"source_url": "https://karnataka.nalsa.gov.in/contact-us/", "source_date": "2026-03-09", "note": "Free legal aid for people who qualify. Open Monday to Saturday 10:00 to 17:30. Closed on the 2nd Saturday; the 4th Saturday until 14:00.", "email": "mskar-slsa@hck.gov.in"}'),
    ('LEGAL_AID', 'fiapo-legal-desk', 'FIAPO legal desk', 'PUBLISHED', NULL, NULL, NULL, '{}', NULL, 'https://www.fiapo.org/rights', '{"source_url": "https://www.fiapo.org/rights", "source_date": "2026-12-15", "note": "Help with animal cruelty and wildlife cases: police complaints, FIRs, legal notices. Their page says they represent people in Delhi courts; ask whether they can help from Bengaluru. Second address: legaldesk@fiapo.org.", "email": "legalaid@fiapo.org"}'),
    ('LEGAL_AID', 'cupa-legal', 'CUPA (Compassion Unlimited Plus Action)', 'PUBLISHED', 'Bengaluru', NULL, NULL, '{}', NULL, 'https://cupabangalore.org', '{"source_url": "https://cupabangalore.org/contact", "source_date": "2026-12-15", "note": "CUPA says it gives free advice on the Prevention of Cruelty to Animals Act and the ABC Rules, and helps with FIRs and legal notices. This email is the one CUPA lists for general contact; the page describing its legal aid could not be opened on 15 Dec 2026.", "email": "communications@cupaindia.org"}'),
    ('LEGAL_AID', 'sahavarthin', 'Sahavarthin Animal Welfare Trust', 'DRAFT', 'Bengaluru', NULL, NULL, '{}', NULL, NULL, '{"source_url": "https://www.deccanherald.com/amp/story/india%2Fkarnataka%2Fbengaluru%2Fbengaluru-how-to-protect-community-dogs-3615012", "source_date": "2025-07-04", "note": "Reported to give free legal counselling to feeders. No contact found: hidden until one is added."}'),
    ('HOME_VET', 'vetic-home-vet', 'Vetic', 'PUBLISHED', 'Bengaluru', NULL, NULL, '{"9217900171"}', NULL, 'https://vetic.in/bengaluru/lp/vet-at-home', '{"source_url": "https://vetic.in/bengaluru/lp/vet-at-home", "source_date": "2026-12-15", "note": "Home vet visit and vaccination at home; book on their website. Vaccines are kept cold and billed separately.", "price_note": "Home visit \u20b9399 (shown as a limited-time offer; \u20b9799 is also shown). Vaccines and medicines are extra. As listed on their site on 15 Dec 2026."}'),
    ('HOME_VET', 'petnest-home-vet', 'ThePetNest', 'PUBLISHED', 'Bengaluru', NULL, NULL, '{}', '+91 93540 74426', 'https://thepetnest.com/veterinary-at-home', '{"source_url": "https://thepetnest.com/veterinary-at-home", "source_date": "2026-12-15", "note": "Home vet visits and home vaccination. Available in selected cities only. They say they do not offer emergency services.", "price_note": "Home visit from \u20b9699 and anti-rabies vaccination package from \u20b91,199; medicines are extra. As listed on their site on 15 Dec 2026."}'),
    ('HOME_VET', 'paws-nexus', 'Paws Nexus Pet Clinic', 'PUBLISHED', 'Bengaluru', 'Gunjur, East Bengaluru', 'New Thippasandra Cross Road, beside Basil Woods School, Gunjur', '{"+91 85500 46444"}', '+91 85500 46444', 'https://pawsnexus.in/', '{"source_url": "https://pawsnexus.in/", "source_date": "2026-12-15", "note": "Home visits from their clinic in Gunjur. Open 10 AM to 8 PM every day, by appointment.", "price_note": "Home visit \u20b9500 within 4 km of the clinic, \u20b9700 for 4 to 8 km, \u20b9900 for 8 to 12 km; further on request. Clinic visit \u20b9300. As listed on their site on 15 Dec 2026.", "service_areas": ["Varthur", "Gunjur", "Balagere", "Madhuranagar", "Muthasandra", "Dommasandra", "Carmelram", "Kodathi Gate", "Katriguppe", "Nerige", "Nekkundi"]}'),
    ('GROOMER', 'petnest-grooming', 'ThePetNest home grooming', 'PUBLISHED', 'Bengaluru', NULL, NULL, '{}', '+91 93540 74426', 'https://thepetnest.com/pet-grooming-at-home-in-bengaluru', '{"source_url": "https://thepetnest.com/pet-grooming-at-home-in-bengaluru", "source_date": "2026-12-15", "note": "Groomers visit 7 days a week, in a morning or evening slot.", "price_note": "Dog grooming \u20b9999 to \u20b92,499, with no travel charge. As listed on their site on 15 Dec 2026.", "service_areas": ["Whitefield", "Marathahalli", "Bellandur", "Brookefield", "KR Puram", "HSR Layout", "Koramangala", "Sarjapur Road", "Electronic City", "BTM Layout", "Indiranagar", "Domlur", "Richmond Town", "Frazer Town", "Jayanagar", "JP Nagar", "Banashankari", "Bannerghatta Road", "Hebbal", "Yelahanka", "Kalyan Nagar", "HRBR Layout", "Thanisandra", "Malleshwaram", "Rajajinagar", "Vijayanagar", "Yeshwanthpur"]}'),
    ('GROOMER', 'tail-it-easy', 'Tail It Easy', 'DRAFT', 'Bengaluru', NULL, NULL, '{}', NULL, NULL, '{"source_url": "https://tribe.best/p/tail.it.easy/mobile-pet-grooming", "source_date": "2026-12-15", "note": "Mobile grooming van across Bengaluru. No contact found, and the page could not be opened on 15 Dec 2026: hidden until a contact is added."}');

-- 8. FAQ answers --------------------------------------------------------------------------------------------

-- The FAQ is written from the sources named in each row. No lawyer has reviewed it yet: reviewer stays empty.
INSERT INTO article (kind, slug, title, body_md, status, position, sources, last_reviewed)
VALUES
    ('LEGAL_FAQ', 'feeding-spots', 'Can I feed community dogs in Bengaluru?', 'Only at the feeding places the city has set up.

In August 2025 the Supreme Court told every city ward to set aside feeding spaces for street dogs, put up notice boards, and not allow feeding on the streets. Anyone feeding on the street against this can be proceeded against.

In February 2026 the Greater Bengaluru Authority (GBA) was reported to have set up about 450 official feeding centres. The reported rules: no food on roads or footpaths, feed when traffic is low, keep the place clean. A news report says there are penalties for feeding elsewhere, but gives no amount. We have not seen the official notice.

To find the nearest centre, call 1533 or ask your ward office. The list and rules can change.', 'PUBLISHED', 1, '[{"url": "https://api.sci.gov.in/supremecourt/2025/41706/41706_2025_3_1501_63567_Order_22-Aug-2025.pdf", "title": "Supreme Court order, 22 August 2025", "date": "2025-08-22"}, {"url": "https://newsfirstprime.com/bengaluru/no-more-random-feeding-of-stray-dogs-gba-enforces-strict-rules-with-450-official-feeding-centres-11105432", "title": "News report on GBA''s 450 feeding centres", "date": "2026-02-14"}]', '2026-12-15'),
    ('LEGAL_FAQ', 'cruelty-now', 'Someone is poisoning, beating or killing a dog. What can I do?', 'If it is happening now, call 112.

Killing, poisoning or maiming any animal is an offence under section 325 of the Bharatiya Nyaya Sanhita (BNS): up to five years in prison, or a fine, or both. Police can act without a court order.

Write down the date, time and place. Take photos or video only if it is safe. Note who was there and who saw it. If the dog is hurt, get it to a vet first: a vet''s report is strong evidence. If it died, ask the vet for a post-mortem. Keep copies of everything you send.

Then make a police complaint (next question). For vets and rescue groups, see the Emergency page.', 'PUBLISHED', 2, '[{"url": "https://animalwrites.in/resources/animal-cruelty-law-india/", "title": "Animal Writes: animal cruelty law in India", "date": "2026-11-18"}, {"url": "https://animalwrites.in/resources/how-to-report-animal-cruelty/", "title": "Animal Writes: how to report animal cruelty and file an FIR", "date": "2026-10-05"}]', '2026-12-15'),
    ('LEGAL_FAQ', 'police-refuse', 'The police will not register my complaint. What now?', 'You can give your complaint at any police station, wherever it happened, and sign it. A copy of the FIR is free.

If they refuse, send what you wrote by post to the Superintendent of Police (BNSS section 173(4)). If that does not work, you can apply to a Magistrate with an affidavit (BNSS section 175(3)).

For some offences, including section 325, the police may do a preliminary enquiry of up to 14 days before registering the FIR, so follow up.

Free legal help: call 15100 (NALSA) or see the contacts below. Keep every receipt, and note who you spoke to and when.', 'PUBLISHED', 3, '[{"url": "https://animalwrites.in/resources/animal-cruelty-law-india/", "title": "Animal Writes: animal cruelty law in India", "date": "2026-11-18"}, {"url": "https://animalwrites.in/resources/how-to-report-animal-cruelty/", "title": "Animal Writes: how to report animal cruelty and file an FIR", "date": "2026-10-05"}, {"url": "https://karnataka.nalsa.gov.in/contact-us/", "title": "NALSA and Karnataka legal services contacts", "date": "2026-03-09"}]', '2026-12-15'),
    ('LEGAL_FAQ', 'rwa-relocation', 'Can my RWA or neighbours remove street dogs from our area?', 'The Animal Birth Control (ABC) Rules 2023 say street dogs are caught, sterilised, vaccinated and returned to the place they came from. They must not be moved somewhere else. A summary of the rules says residents'' associations are expected to help arrange feeding spots, and that local Animal Welfare Committees settle disputes.

There is one exception. The Supreme Court (November 2025, repeated on 19 May 2026) said dogs found on the premises of schools, colleges, hospitals, sports complexes, bus stands, railway stations and airports are not to be released back there after sterilisation.

Whether gated housing societies are covered is not clear from what we could read. Ask a lawyer.

If there is a dispute, do not argue in person. Call 1533 or ask for the Animal Welfare Committee.', 'PUBLISHED', 4, '[{"url": "https://animalwrites.in/resources/animal-birth-control-abc-explained/", "title": "Animal Writes: ABC explained (a summary of the ABC Rules 2023)", "date": "2026-10-05"}, {"url": "https://animalwrites.in/library/animal-birth-control-rules-2023/", "title": "Animal Writes: summary of the ABC Rules 2023", "date": "2023-03-10"}, {"url": "https://www.scconline.com/blog/post/2026/05/20/key-takeaways-supreme-court-stray-dogs-case-sc/", "title": "SCC Online: key takeaways of the 19 May 2026 judgment (a summary)", "date": "2026-05-20"}]', '2026-12-15'),
    ('LEGAL_FAQ', 'city-capture', 'Can the city pick up or put down dogs?', 'Dogs may be caught to be sterilised and vaccinated, and then are released. Dogs caught in the institutions listed in the last answer are not to be put back there.

Putting a dog down is allowed only for dogs that are rabid, incurably ill, or shown to be dangerous, after a vet has examined them, and in line with the law (summary of the 19 May 2026 judgment).', 'PUBLISHED', 5, '[{"url": "https://www.scconline.com/blog/post/2026/05/20/key-takeaways-supreme-court-stray-dogs-case-sc/", "title": "SCC Online: key takeaways of the 19 May 2026 judgment (a summary)", "date": "2026-05-20"}]', '2026-12-15'),
    ('LEGAL_FAQ', 'feeder-liability', 'Am I responsible if a dog I feed bites someone?', 'On the premises of an institution, the 19 May 2026 judgment says people and groups who feed or keep dogs must give an affidavit accepting responsibility (liability in tort, meaning they can be sued) for harm the dogs cause.

For feeding elsewhere, what we could read does not settle how far a feeder is responsible. Do not assume you are safe. Feed at the approved places, get the dogs vaccinated and sterilised through 1533 or a recognised organisation, and keep the place clean. If you feed regularly, talk to a lawyer.', 'PUBLISHED', 6, '[{"url": "https://www.scconline.com/blog/post/2026/05/20/key-takeaways-supreme-court-stray-dogs-case-sc/", "title": "SCC Online: key takeaways of the 19 May 2026 judgment (a summary)", "date": "2026-05-20"}]', '2026-12-15'),
    ('LEGAL_FAQ', 'who-sterilises', 'Who is allowed to sterilise street dogs?', 'Only organisations recognised by the Animal Welfare Board of India, working with the city''s ABC programme. To arrange it, call 1533.', 'PUBLISHED', 7, '[{"url": "https://animalwrites.in/resources/animal-birth-control-abc-explained/", "title": "Animal Writes: ABC explained (a summary of the ABC Rules 2023)", "date": "2026-10-05"}, {"url": "https://animalwrites.in/library/animal-birth-control-rules-2023/", "title": "Animal Writes: summary of the ABC Rules 2023", "date": "2023-03-10"}]', '2026-12-15'),
    ('LEGAL_FAQ', 'own-pet-cruelty', 'Is cruelty to my own pet a crime?', 'Yes. The Prevention of Cruelty to Animals Act 1960, section 11, covers cruelty such as beating or leaving an animal without food or water. The fines are small: Rs 10 to 50 for a first offence, and Rs 25 to 100 or up to three months in prison, or both, for a second one within three years.

Killing or maiming an animal is a much more serious offence under BNS section 325.', 'PUBLISHED', 8, '[{"url": "https://animalwrites.in/resources/animal-cruelty-law-india/", "title": "Animal Writes: animal cruelty law in India", "date": "2026-11-18"}]', '2026-12-15'),
    ('LEGAL_FAQ', 'posting-online', 'Can I post online about a cruelty case?', 'Yes, but carefully. Stick to facts you can show. Share the complaint or FIR number. Do not name or show private people: defamation can be a crime under BNS section 356, and a wrong accusation can hurt you.

This is general guidance, not legal advice.', 'PUBLISHED', 9, '[{"url": "https://indiacode.gov.in/handle/123456789/545816", "title": "Bharatiya Nyaya Sanhita 2023, section 356 (we could not open the text: please check it)", "date": "2026-12-15"}, {"url": "https://animalwrites.in/resources/how-to-report-animal-cruelty/", "title": "Animal Writes: how to report animal cruelty and file an FIR", "date": "2026-10-05"}]', '2026-12-15'),
    ('LEGAL_FAQ', 'free-legal-help', 'Where can I get free legal help?', 'Call NALSA on 15100. Free legal aid is for people who qualify, so ask what you need to show. You can also write to the Karnataka State Legal Services Authority, FIAPO''s legal desk or CUPA. Their details are below.', 'PUBLISHED', 10, '[{"url": "https://karnataka.nalsa.gov.in/contact-us/", "title": "NALSA and Karnataka legal services contacts", "date": "2026-03-09"}, {"url": "https://www.fiapo.org/rights", "title": "FIAPO legal desk", "date": "2026-12-15"}, {"url": "https://cupabangalore.org/contact", "title": "CUPA Bangalore contact page", "date": "2026-12-15"}]', '2026-12-15');

-- General FAQs: rescue, sterilisation, feeding, neighbours. Medical ones show "vet review pending".
-- No lawyer or vet has reviewed any of them: reviewer stays empty. Sources are named in each row; the one we
-- could not open (the PIB press release) says so.

INSERT INTO article (kind, topic, slug, title, body_md, status, position, sources, last_reviewed, needs_vet)
VALUES
    ('FAQ', 'RESCUE', 'injured-dog', 'I found an injured dog. What should I do first?', 'Keep yourself safe first: an injured dog may bite out of fear. Keep traffic away. Do not force food or water.

Do not move the dog unless it is in danger. If it must be moved, slide it onto a sheet or board.

Call a rescue group or a 24x7 hospital from the Emergency page, and stay nearby until help arrives.', 'PUBLISHED', 1, '[{"url": "/emergency", "title": "Dog World Emergency page (contacts not yet checked)", "date": "2026-12-15"}, {"url": "https://cupabangalore.org/contact", "title": "CUPA Bangalore contact page", "date": "2026-12-15"}]', '2026-12-15', true),
    ('FAQ', 'RESCUE', 'night-rescue', 'It is night and the rescue groups are not answering. What now?', 'Go to a hospital that is open all night. Cessna Lifeline in Domlur says on its own website that it is open 24/7 for emergencies (+91 76763 65365). Other hospitals on the Emergency page are reported to be open 24 hours: call first.

CUPA''s Trauma and Rescue Centre, where injured animals are reported, is open 10 am to 5 pm every day. Praana Foundation is reported to run a 24/7 ambulance for Brookfield and Whitefield, but we have not confirmed it.', 'PUBLISHED', 2, '[{"url": "https://cessnalifeline.com/", "title": "Cessna Lifeline", "date": "2026-12-15"}, {"url": "https://cupabangalore.org/contact", "title": "CUPA Bangalore contact page", "date": "2026-12-15"}, {"url": "/emergency", "title": "Dog World Emergency page (contacts not yet checked)", "date": "2026-12-15"}]', '2026-12-15', false),
    ('FAQ', 'RESCUE', 'who-pays', 'Who pays for treating a street dog?', 'Some NGO centres treat street dogs free or at a lower price. Private hospitals charge their normal fees.

For a big bill, some crowdfunding platforms such as Milaap, Ketto and ImpactGuru can be used. Milaap''s own page says it can pay emergency funds directly to the hospital, so the money does not pass through you. That is the company''s claim: read the terms first.

Dog World does not collect or handle any money.', 'PUBLISHED', 3, '[{"url": "https://pages.milaap.org/comparing-crowdfunding-platforms-in-india", "title": "Milaap: comparing crowdfunding platforms (the company''s own page)", "date": "undated"}]', '2026-12-15', false),
    ('FAQ', 'RESCUE', 'puppies-alone', 'I found puppies with no mother around. Should I take them?', 'Not straight away. The mother is often nearby, looking for food.

Watch from a distance for a few hours. If the puppies are in danger, cold, injured, or she does not come back, call a rescue group from the Emergency page.

This is general guidance, not from a published source.', 'PUBLISHED', 4, '[{"url": "/emergency", "title": "Dog World Emergency page (contacts not yet checked)", "date": "2026-12-15"}]', '2026-12-15', true),
    ('FAQ', 'RESCUE', 'adopt-street-dog', 'Can I adopt a street dog?', 'Yes. You can adopt through an animal welfare organisation. You can also adopt a local dog you already know. Get it vaccinated and sterilised through a vet.

The BBMP FAQ says this. That FAQ was written under the 2001 ABC Rules. The 2023 Rules replaced them, and the Supreme Court''s 2025 and 2026 orders apply too.', 'PUBLISHED', 5, '[{"url": "https://site.bbmp.gov.in/documents/FAQ.pdf", "title": "BBMP FAQ on street dogs (undated, written under the 2001 rules)", "date": "undated"}]', '2026-12-15', false),
    ('FAQ', 'STERILISATION', 'get-sterilised', 'How do I get a street dog in my area sterilised?', 'Call 1533, the city''s helpline for the Animal Birth Control (ABC) programme. Only organisations recognised by the Animal Welfare Board of India may carry out ABC.

CUPA runs a subsidised spay and neuter centre for dogs at Dommasandra (open 9 am to 3 pm, Monday to Saturday; email cupasncdogs@cupaindia.org).', 'PUBLISHED', 6, '[{"url": "https://www.pib.gov.in/PressReleaseIframePage.aspx?PRID=1917510", "title": "PIB on the Animal Birth Control Rules 2023 (we could not open it to check)", "date": "2023"}, {"url": "https://animalwrites.in/resources/animal-birth-control-abc-explained/", "title": "Animal Writes: ABC explained (a summary of the 2023 Rules)", "date": "2026-10-05"}, {"url": "https://cupabangalore.org/contact", "title": "CUPA Bangalore contact page", "date": "2026-12-15"}]', '2026-12-15', false),
    ('FAQ', 'STERILISATION', 'sterilised-ear-notch', 'How can I tell if a dog is already sterilised?', 'Look at the ears. A sterilised street dog usually has a small V-shaped cut, or notch, at the tip of one ear. The BBMP FAQ says this. That FAQ was written under the 2001 ABC Rules. The 2023 Rules replaced them, and the Supreme Court''s 2025 and 2026 orders apply too.', 'PUBLISHED', 7, '[{"url": "https://site.bbmp.gov.in/documents/FAQ.pdf", "title": "BBMP FAQ on street dogs (undated, written under the 2001 rules)", "date": "undated"}]', '2026-12-15', false),
    ('FAQ', 'STERILISATION', 'dog-returns', 'Will the dog come back to my street after sterilisation?', 'Yes. The dog must be returned to the same area where it was caught. Moving it somewhere else is not allowed.

There is one exception. The Supreme Court''s November 2025 order says dogs taken from schools, colleges, hospitals, sports complexes, bus stands and railway stations are not to be released back there. Whether it covers gated housing societies is unclear.', 'PUBLISHED', 8, '[{"url": "https://www.pib.gov.in/PressReleaseIframePage.aspx?PRID=1917510", "title": "PIB on the Animal Birth Control Rules 2023 (we could not open it to check)", "date": "2023"}, {"url": "https://animalwrites.in/resources/animal-birth-control-abc-explained/", "title": "Animal Writes: ABC explained (a summary of the 2023 Rules)", "date": "2026-10-05"}, {"url": "https://www.scconline.com/blog/post/2026/05/20/key-takeaways-supreme-court-stray-dogs-case-sc/", "title": "SCC Online: summary of the Supreme Court''s 7 Nov 2025 and 19 May 2026 orders", "date": "2026-05-20"}]', '2026-12-15', false),
    ('FAQ', 'STERILISATION', 'sterilise-biting', 'Does sterilising a dog stop it biting?', 'It helps, but only partly. A sterilised dog is less likely to fight over mates or to guard puppies. The anti-rabies vaccine given with the surgery protects against rabies.

It does not remove fear, or reactions about food and territory. Give dogs space, and do not corner them or disturb them while they eat.

The BBMP FAQ says this. That FAQ was written under the 2001 ABC Rules. The 2023 Rules replaced them, and the Supreme Court''s 2025 and 2026 orders apply too.', 'PUBLISHED', 9, '[{"url": "https://site.bbmp.gov.in/documents/FAQ.pdf", "title": "BBMP FAQ on street dogs (undated, written under the 2001 rules)", "date": "undated"}]', '2026-12-15', true),
    ('FAQ', 'FEEDING', 'feeding-spots', 'Where are the feeding spots?', 'The Greater Bengaluru Authority (GBA) was reported in February 2026 to have about 450 official feeding centres. Ask your ward office or call 1533 for the nearest one. We have not seen the official list.

BBMP''s July 2024 guidelines say residents'' associations should mark a feeding spot in their area. Dog World will show feeding spots only when an official body has approved them.', 'PUBLISHED', 10, '[{"url": "https://newsfirstprime.com/bengaluru/no-more-random-feeding-of-stray-dogs-gba-enforces-strict-rules-with-450-official-feeding-centres-11105432", "title": "News report on GBA''s 450 feeding centres", "date": "2026-02-14"}, {"url": "https://www.deccanherald.com/india/karnataka/bengaluru/a-rule-to-leash-pets-with-love-and-care-3327398", "title": "Deccan Herald on BBMP''s July 2024 guidelines for pets", "date": "2024-12-21"}]', '2026-12-15', false),
    ('FAQ', 'FEEDING', 'feed-without-complaints', 'How should I feed so that neighbours do not complain?', 'Feed at the designated spot, at a time when few people are about. Give only what the dogs will eat. Clean up afterwards, and do not leave plastic or leftovers.

Keep the dogs sterilised and vaccinated. One news report quotes a suggestion of no more than about five dogs at one spot. That is a suggestion, not a rule we could find.

The BBMP FAQ also gives feeding advice. That FAQ was written under the 2001 ABC Rules. The 2023 Rules replaced them, and the Supreme Court''s 2025 and 2026 orders apply too.', 'PUBLISHED', 11, '[{"url": "https://newsfirstprime.com/bengaluru/no-more-random-feeding-of-stray-dogs-gba-enforces-strict-rules-with-450-official-feeding-centres-11105432", "title": "News report on GBA''s 450 feeding centres", "date": "2026-02-14"}, {"url": "https://site.bbmp.gov.in/documents/FAQ.pdf", "title": "BBMP FAQ on street dogs (undated, written under the 2001 rules)", "date": "undated"}, {"url": "https://www.deccanherald.com/amp/story/india%2Fkarnataka%2Fbengaluru%2Fbengaluru-how-to-protect-community-dogs-3615012", "title": "Deccan Herald on protecting community dogs and feeders", "date": "2025-07-04"}]', '2026-12-15', false),
    ('FAQ', 'FEEDING', 'rwa-stop-feeding', 'Can my RWA stop me feeding or fine me?', 'Since 2025 and 2026, feeding is meant to happen only at designated spots. The Supreme Court ordered this in August 2025, and the GBA is reported to enforce it, so feeding elsewhere can be penalised.

At a designated spot, an RWA should not harass a feeder. A dispute can go to an Animal Welfare Committee, or to 1533. In June 2025 the Animal Welfare Board of India asked a Mumbai society to form such a committee after a feeder complained.', 'PUBLISHED', 12, '[{"url": "https://api.sci.gov.in/supremecourt/2025/41706/41706_2025_3_1501_63567_Order_22-Aug-2025.pdf", "title": "Supreme Court order, 22 August 2025", "date": "2025-08-22"}, {"url": "https://newsfirstprime.com/bengaluru/no-more-random-feeding-of-stray-dogs-gba-enforces-strict-rules-with-450-official-feeding-centres-11105432", "title": "News report on GBA''s 450 feeding centres", "date": "2026-02-14"}, {"url": "https://www.freepressjournal.in/mumbai/mumbai-news-awbi-directs-powai-society-to-form-animal-welfare-committee-after-alleged-dog-relocation-attempt-feeder-harassment", "title": "Free Press Journal: AWBI asks a Powai society to form an animal welfare committee", "date": "2025-06-21"}]', '2026-12-15', false),
    ('FAQ', 'NEIGHBOURS', 'neighbours-remove-dogs', 'My neighbours or RWA want the street dogs removed. Can they?', 'Not by force, and not by moving them. Relocating street dogs is not allowed, except from the institutions described above. For a specific dog that is causing a problem, they can call 1533.

Beating, poisoning or taking dogs away by force is a crime. If it is happening, call 112 and file a complaint. Killing or poisoning a dog is an offence under section 325 of the Bharatiya Nyaya Sanhita.', 'PUBLISHED', 13, '[{"url": "https://www.pib.gov.in/PressReleaseIframePage.aspx?PRID=1917510", "title": "PIB on the Animal Birth Control Rules 2023 (we could not open it to check)", "date": "2023"}, {"url": "https://www.scconline.com/blog/post/2026/05/20/key-takeaways-supreme-court-stray-dogs-case-sc/", "title": "SCC Online: summary of the Supreme Court''s 7 Nov 2025 and 19 May 2026 orders", "date": "2026-05-20"}, {"url": "https://animalwrites.in/resources/animal-cruelty-law-india/", "title": "Animal Writes: animal cruelty law in India", "date": "2026-11-18"}]', '2026-12-15', false),
    ('FAQ', 'NEIGHBOURS', 'society-pet-rules', 'My society wants to ban pets, force muzzles or ban lifts for dogs. Can it?', 'Under BBMP''s July 2024 guidelines, based on the Animal Welfare Board of India''s, an association should not ban pets or force muzzles. Leashed pets should be allowed in common areas, and the association should set walking times. Barking is handled case by case.

These are guidelines, and reports say enforcement has been slow. If your society is not following them, call 1533 or ask a lawyer.', 'PUBLISHED', 14, '[{"url": "https://www.deccanherald.com/india/karnataka/bengaluru/a-rule-to-leash-pets-with-love-and-care-3327398", "title": "Deccan Herald on BBMP''s July 2024 guidelines for pets", "date": "2024-12-21"}]', '2026-12-15', false),
    ('FAQ', 'NEIGHBOURS', 'neighbour-complaint-pet', 'A neighbour complains about my pet''s barking or mess. What should I do?', 'Talk to them first. A pet owner is expected to keep the dog on a leash on walks, pick up its poop, and clean the lift or stairs if the dog makes a mess there. Adults should supervise children who walk dogs.

The society can deal with persistent barking case by case.', 'PUBLISHED', 15, '[{"url": "https://www.deccanherald.com/india/karnataka/bengaluru/a-rule-to-leash-pets-with-love-and-care-3327398", "title": "Deccan Herald on BBMP''s July 2024 guidelines for pets", "date": "2024-12-21"}]', '2026-12-15', false),
    ('FAQ', 'NEIGHBOURS', 'feeder-threatened', 'I am being threatened or abused for feeding. What can I do?', 'Stay calm and do not argue. Record it if it is safe to do so. Write down dates, times and names in a log.

File a police complaint: threats and assault can be an FIR. For free legal help call 15100, or see the contacts on the Legal help page.', 'PUBLISHED', 16, '[{"url": "https://www.deccanherald.com/amp/story/india%2Fkarnataka%2Fbengaluru%2Fbengaluru-how-to-protect-community-dogs-3615012", "title": "Deccan Herald on protecting community dogs and feeders", "date": "2025-07-04"}, {"url": "https://animalwrites.in/resources/how-to-report-animal-cruelty/", "title": "Animal Writes: how to report animal cruelty and file an FIR", "date": "2026-10-05"}, {"url": "https://karnataka.nalsa.gov.in/contact-us/", "title": "NALSA and Karnataka legal services contacts", "date": "2026-03-09"}]', '2026-12-15', false),
    ('FAQ', 'NEIGHBOURS', 'dog-bite', 'A dog bit someone. What now?', 'Wash the wound with soap and running water for at least 15 minutes. Then see a doctor or go to a hospital as soon as you can, ideally the same day, to ask about anti-rabies vaccination. Do not wait to see whether the dog falls ill.

Report the bite to 1533.', 'PUBLISHED', 17, '[{"url": "https://www.who.int/news-room/fact-sheets/detail/rabies", "title": "WHO: rabies fact sheet", "date": "2026-09-17"}, {"url": "https://www.deccanherald.com/india/karnataka/bengaluru/a-rule-to-leash-pets-with-love-and-care-3327398", "title": "Deccan Herald on BBMP''s July 2024 guidelines for pets", "date": "2024-12-21"}]', '2026-12-15', true);
