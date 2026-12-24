-- Dog World: the rest of the Phase 1 tables (2026-12-24).
-- With V1 this makes the 13 tables of Phase1.md section 4: app_user, user_token, dog_world_properties, place,
-- article (V1) and food_item, breed, dog, shop_link, suggestion, content_revision, media_file, site_setting (here).
-- Content rows (first aid, foods, breeds, street dog guide) come in V3, written by the content work.
--
-- Same rules as V1: few tables, small lists in JSONB, soft delete only (deleted_at, deleted_by on every table),
-- unique indexes skip deleted rows, times in UTC.
--
-- Contents:
--   1. Search helper
--   2. Columns added to article and place
--   3. Knowledge: food_item, breed
--   4. Health Card: dog
--   5. Shop: shop_link
--   6. People's input and admin: suggestion, content_revision, media_file, site_setting
--   7. Settings rows
--   8. Rough locations for the V1 listings

-- 1. Search helper ------------------------------------------------------------------------------------------

-- Generated columns need IMMUTABLE functions, and array_to_string is only STABLE. Joining a text[] with spaces
-- gives the same answer every time, so this wrapper is safe to mark IMMUTABLE.
CREATE FUNCTION dw_join(items text[]) RETURNS text
    LANGUAGE sql IMMUTABLE PARALLEL SAFE
    RETURN coalesce(array_to_string(items, ' '), '');

-- 2. Columns added to article and place ---------------------------------------------------------------------

-- First aid guides show these as separate blocks. body_md stays for longer text (law guide, FAQ answers).
ALTER TABLE article
    ADD COLUMN signs      text[]  NOT NULL DEFAULT '{}',   -- words a worried person types: "vomiting", "zeher"
    ADD COLUMN urgent     boolean NOT NULL DEFAULT false,  -- go to a vet now; shown first and on Emergency
    ADD COLUMN red_flags  jsonb   NOT NULL DEFAULT '[]',   -- list of strings
    ADD COLUMN steps      jsonb   NOT NULL DEFAULT '[]',   -- list of strings, in order
    ADD COLUMN donts      jsonb   NOT NULL DEFAULT '[]',   -- list of strings
    ADD COLUMN can_wait   text    NOT NULL DEFAULT '',     -- when it can wait, or "it cannot wait"
    ADD COLUMN created_by bigint REFERENCES app_user (id),
    ADD COLUMN updated_by bigint REFERENCES app_user (id),
    ADD COLUMN search_vector tsvector GENERATED ALWAYS AS (
        setweight(to_tsvector('english', title), 'A') ||
        setweight(to_tsvector('english', dw_join(signs)), 'A') ||
        setweight(to_tsvector('english', summary), 'B') ||
        setweight(to_tsvector('english', body_md), 'C')) STORED;

ALTER TABLE article DROP CONSTRAINT article_kind_check;
ALTER TABLE article ADD CONSTRAINT article_kind_check
    CHECK (kind IN ('FIRST_AID', 'LAW_GUIDE', 'GENERAL', 'LEGAL_FAQ', 'FAQ', 'PAGE'));

CREATE INDEX article_search_idx ON article USING gin (search_vector) WHERE deleted_at IS NULL;

ALTER TABLE place
    ADD COLUMN created_by bigint REFERENCES app_user (id),
    ADD COLUMN updated_by bigint REFERENCES app_user (id),
    ADD COLUMN search_vector tsvector GENERATED ALWAYS AS (
        setweight(to_tsvector('english', name), 'A') ||
        setweight(to_tsvector('english', coalesce(area, '') || ' ' || coalesce(city, '') || ' ' ||
                                         coalesce(ward, '')), 'B') ||
        setweight(to_tsvector('english', coalesce(details ->> 'note', '')), 'C')) STORED;

CREATE INDEX place_search_idx ON place USING gin (search_vector) WHERE deleted_at IS NULL;
-- "Nearest first": a bounding box on these two columns, then distance in Java.
CREATE INDEX place_location_idx ON place (latitude, longitude)
    WHERE deleted_at IS NULL AND status = 'PUBLISHED' AND latitude IS NOT NULL;

-- 3. Knowledge ----------------------------------------------------------------------------------------------

-- "Is it safe?": one row per food or plant.
CREATE TABLE food_item (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    slug          text        NOT NULL,
    name          text        NOT NULL,
    aliases       text[]      NOT NULL DEFAULT '{}',      -- other names, Hindi and Kannada words too
    verdict       text        NOT NULL CHECK (verdict IN ('SAFE', 'CAUTION', 'TOXIC')),
    why           text        NOT NULL,
    symptoms      text        NOT NULL DEFAULT '',        -- what eating it can cause
    what_to_do    text        NOT NULL DEFAULT '',        -- if eaten
    guide_slug    text,                                   -- first aid article to open, e.g. 'poisoning'
    status        text        NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'IN_REVIEW', 'PUBLISHED', 'ARCHIVED')),
    reviewer      jsonb       NOT NULL DEFAULT '{}',      -- {name, registration_no, council}; empty: vet review pending
    reviewed_at   date,
    sources       jsonb       NOT NULL DEFAULT '[]',      -- [{url, title, date}]
    created_at    timestamptz NOT NULL DEFAULT now(),
    updated_at    timestamptz NOT NULL DEFAULT now(),
    created_by    bigint REFERENCES app_user (id),
    updated_by    bigint REFERENCES app_user (id),
    deleted_at    timestamptz,
    deleted_by    bigint REFERENCES app_user (id),
    search_vector tsvector GENERATED ALWAYS AS (
        setweight(to_tsvector('english', name), 'A') ||
        setweight(to_tsvector('english', dw_join(aliases)), 'A') ||
        setweight(to_tsvector('english', why), 'C')) STORED
);

CREATE UNIQUE INDEX food_item_slug_idx ON food_item (slug) WHERE deleted_at IS NULL;
CREATE INDEX food_item_search_idx ON food_item USING gin (search_vector) WHERE deleted_at IS NULL;

-- Breeds, Indian breeds first.
CREATE TABLE breed (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    slug           text        NOT NULL,
    name           text        NOT NULL,
    aliases        text[]      NOT NULL DEFAULT '{}',
    is_indian      boolean     NOT NULL DEFAULT false,
    size           text        NOT NULL CHECK (size IN ('SMALL', 'MEDIUM', 'LARGE')),
    energy         text        NOT NULL CHECK (energy IN ('LOW', 'MEDIUM', 'HIGH')),
    coat           text        NOT NULL CHECK (coat IN ('SHORT', 'MEDIUM', 'LONG')),
    heat_tolerance text        NOT NULL CHECK (heat_tolerance IN ('LOW', 'MEDIUM', 'HIGH')),  -- copes with Indian heat
    apartment_fit  boolean     NOT NULL DEFAULT false,
    weight_kg      jsonb       NOT NULL DEFAULT '{}',     -- {min, max}
    lifespan_years jsonb       NOT NULL DEFAULT '{}',     -- {min, max}
    origin         text        NOT NULL DEFAULT '',
    tagline        text        NOT NULL DEFAULT '',
    tabs           jsonb       NOT NULL DEFAULT '{}',     -- {overview, food, care, india}, plain text or Markdown
    health_items   jsonb       NOT NULL DEFAULT '[]',     -- [{kind: DISEASE | ALLERGY | FOOD, name, note}]
    photos         jsonb       NOT NULL DEFAULT '[]',     -- [{media_id, alt, credit}]
    tone           text        NOT NULL DEFAULT '#e5e7eb', -- plain colour for the card until a photo exists
    position       integer     NOT NULL DEFAULT 0,
    status         text        NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'IN_REVIEW', 'PUBLISHED', 'ARCHIVED')),
    reviewer       jsonb       NOT NULL DEFAULT '{}',
    reviewed_at    date,
    sources        jsonb       NOT NULL DEFAULT '[]',
    created_at     timestamptz NOT NULL DEFAULT now(),
    updated_at     timestamptz NOT NULL DEFAULT now(),
    created_by     bigint REFERENCES app_user (id),
    updated_by     bigint REFERENCES app_user (id),
    deleted_at     timestamptz,
    deleted_by     bigint REFERENCES app_user (id),
    search_vector  tsvector GENERATED ALWAYS AS (
        setweight(to_tsvector('english', name), 'A') ||
        setweight(to_tsvector('english', dw_join(aliases)), 'A') ||
        setweight(to_tsvector('english', tagline || ' ' || origin), 'B')) STORED
);

CREATE UNIQUE INDEX breed_slug_idx ON breed (slug) WHERE deleted_at IS NULL;
CREATE INDEX breed_search_idx ON breed USING gin (search_vector) WHERE deleted_at IS NULL;

-- 4. Health Card --------------------------------------------------------------------------------------------

-- One table for both kinds of dog. OWNED: a person's own dog (the Health Card), private to its owner.
-- RESCUE: kept for Phase 2; placements (adopter and fosterer details) are personal data and never shown in
-- Phase 1 screens or APIs.
CREATE TABLE dog (
    id                   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kind                 text        NOT NULL DEFAULT 'OWNED' CHECK (kind IN ('OWNED', 'RESCUE')),
    owner_user_id        bigint REFERENCES app_user (id),
    name                 text        NOT NULL,
    photo_media_id       bigint,
    breed                text        NOT NULL DEFAULT '',  -- as the owner writes it ("Indie", "Lab mix")
    breed_slug           text,                             -- set when it matches a breed page
    sex                  text        CHECK (sex IN ('MALE', 'FEMALE')),
    birth_date           date,
    birth_date_is_approx boolean     NOT NULL DEFAULT false,
    sterilised           boolean     NOT NULL DEFAULT false,
    microchip            text,
    colour               text        NOT NULL DEFAULT '',
    city                 text,
    -- {vaccinations: [{name, given_on, next_due, vet}], parasite_treatments: [{type: DEWORMING | TICK_FLEA,
    --  product, given_on, next_due}], allergies: [], conditions: [], medicines: [{name, dose, from, to}],
    --  weights: [{date, kg}], vet: {name, clinic, phone}, emergency_contact: {name, phone}}
    health               jsonb       NOT NULL DEFAULT '{}',
    next_due_date        date,                             -- earliest next_due in health; set on every save
    -- RESCUE dogs only (Phase 2 screens).
    description          text,
    current_status       text CHECK (current_status IN ('WITH_RESCUER', 'IN_FOSTER', 'ADOPTED', 'RETURNED', 'DECEASED')),
    rescued_by           text,
    placements           jsonb       NOT NULL DEFAULT '[]',
    created_at           timestamptz NOT NULL DEFAULT now(),
    updated_at           timestamptz NOT NULL DEFAULT now(),
    deleted_at           timestamptz,
    deleted_by           bigint REFERENCES app_user (id),
    CHECK (kind <> 'OWNED' OR owner_user_id IS NOT NULL)
);

CREATE INDEX dog_owner_idx ON dog (owner_user_id) WHERE deleted_at IS NULL;
CREATE INDEX dog_next_due_idx ON dog (next_due_date) WHERE deleted_at IS NULL AND next_due_date IS NOT NULL;

-- 5. Shop ---------------------------------------------------------------------------------------------------

-- Links to products sold by partner stores. Dog World sells nothing itself in Phase 1.
CREATE TABLE shop_link (
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title           text        NOT NULL,
    category        text        NOT NULL CHECK (category IN ('FOOD', 'HEALTH', 'WALK', 'HOME', 'PLAY')),
    partner         text        NOT NULL,
    url             text        NOT NULL CHECK (url LIKE 'https://%'),
    image_media_id  bigint,
    price_text      text        NOT NULL DEFAULT '',      -- "about ₹1,200"; a note, never a price we charge
    why             text        NOT NULL DEFAULT '',
    tone            text        NOT NULL DEFAULT '#e5e7eb',
    position        integer     NOT NULL DEFAULT 0,
    status          text        NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    last_checked_at date,
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now(),
    created_by      bigint REFERENCES app_user (id),
    updated_by      bigint REFERENCES app_user (id),
    deleted_at      timestamptz,
    deleted_by      bigint REFERENCES app_user (id)
);

CREATE INDEX shop_link_list_idx ON shop_link (category, position) WHERE deleted_at IS NULL AND status = 'PUBLISHED';

-- 6. People's input and admin -------------------------------------------------------------------------------

-- "Report wrong info" and "suggest an edit" from signed-in people with a verified email.
CREATE TABLE suggestion (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id       bigint      NOT NULL REFERENCES app_user (id),
    target_type   text        NOT NULL CHECK (target_type IN ('PLACE', 'ARTICLE', 'FOOD', 'BREED', 'SHOP_LINK', 'OTHER')),
    target_id     bigint,
    target_label  text        NOT NULL DEFAULT '',        -- the name shown in the admin queue
    message       text        NOT NULL CHECK (length(message) BETWEEN 5 AND 2000),
    status        text        NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'ACCEPTED', 'REJECTED')),
    reviewer_id   bigint REFERENCES app_user (id),
    reviewer_note text,
    reviewed_at   timestamptz,
    created_at    timestamptz NOT NULL DEFAULT now(),
    deleted_at    timestamptz,
    deleted_by    bigint REFERENCES app_user (id)
);

CREATE INDEX suggestion_queue_idx ON suggestion (status, created_at) WHERE deleted_at IS NULL;
CREATE INDEX suggestion_user_idx ON suggestion (user_id) WHERE deleted_at IS NULL;

-- A copy of a content row after each admin save, so changes can be seen and undone by hand.
CREATE TABLE content_revision (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    target_type text        NOT NULL CHECK (target_type IN ('PLACE', 'ARTICLE', 'FOOD', 'BREED', 'SHOP_LINK', 'SITE_SETTING')),
    target_id   bigint      NOT NULL,
    version     integer     NOT NULL,
    snapshot    jsonb       NOT NULL,
    editor_id   bigint REFERENCES app_user (id),
    created_at  timestamptz NOT NULL DEFAULT now(),
    deleted_at  timestamptz,
    deleted_by  bigint REFERENCES app_user (id)
);

CREATE UNIQUE INDEX content_revision_version_idx ON content_revision (target_type, target_id, version)
    WHERE deleted_at IS NULL;

-- Uploaded pictures. The file lives on disk (dogworld.media-dir) under a random storage_key.
CREATE TABLE media_file (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    storage_key text        NOT NULL,
    mime        text        NOT NULL CHECK (mime IN ('image/jpeg', 'image/png', 'image/webp')),
    size_bytes  integer     NOT NULL CHECK (size_bytes > 0),
    width       integer,
    height      integer,
    uploader_id bigint REFERENCES app_user (id),
    visibility  text        NOT NULL DEFAULT 'PRIVATE' CHECK (visibility IN ('PUBLIC', 'PRIVATE')),
    created_at  timestamptz NOT NULL DEFAULT now(),
    deleted_at  timestamptz,
    deleted_by  bigint REFERENCES app_user (id)
);

CREATE UNIQUE INDEX media_file_key_idx ON media_file (storage_key) WHERE deleted_at IS NULL;
CREATE INDEX media_file_uploader_idx ON media_file (uploader_id) WHERE deleted_at IS NULL;

ALTER TABLE dog ADD CONSTRAINT dog_photo_fk FOREIGN KEY (photo_media_id) REFERENCES media_file (id);
ALTER TABLE shop_link ADD CONSTRAINT shop_link_image_fk FOREIGN KEY (image_media_id) REFERENCES media_file (id);

-- Content the admin edits that is not a list: home page notice, partner strip order, footer text.
-- Technical settings stay in dog_world_properties.
CREATE TABLE site_setting (
    key        text        PRIMARY KEY,
    value      jsonb       NOT NULL,
    updated_at timestamptz NOT NULL DEFAULT now(),
    updated_by bigint REFERENCES app_user (id),
    deleted_at timestamptz,
    deleted_by bigint REFERENCES app_user (id)
);

INSERT INTO site_setting (key, value) VALUES
    ('home.notice', '{"text": "", "tone": "info"}'),
    ('grievance.officer', '{"name": "Rishi", "email": "", "response_days": 15}');

-- 7. Settings rows ------------------------------------------------------------------------------------------

INSERT INTO dog_world_properties (prop_key, prop_value, encrypted, description) VALUES
    ('dogworld.cities', 'Bengaluru', false, 'Cities offered in the city picker, comma separated, first is the default'),
    ('dogworld.content.preview-in-review', 'false', false,
     'Development only: show IN_REVIEW articles, foods and breeds to everyone, marked "vet review pending"'),
    ('dogworld.content.cache', '10m', false, 'How long public content lists are kept in memory (edits clear it at once)'),
    ('dogworld.health-card.due-soon-days', '30', false, 'A vaccine or treatment is "due soon" this many days ahead'),
    ('dogworld.health-card.max-dogs', '20', false, 'Most dogs on one account'),
    ('dogworld.media.max-bytes', '5242880', false, 'Largest picture upload, in bytes'),
    ('dogworld.rate-limit.suggestion-user', '10/1h', false, 'Suggestions sent by one user'),
    ('dogworld.rate-limit.search-ip', '60/1m', false, 'Searches from one address'),
    ('dogworld.map.tile-url', 'https://tile.openstreetmap.org/{z}/{x}/{y}.png', false,
     'Map pictures. OpenStreetMap''s own server is for light use only: pick a provider before launch. The site''s security policy allows this host'),
    ('dogworld.map.attribution', '© OpenStreetMap contributors', false, 'Credit shown on the map, as the tile provider asks');

UPDATE dog_world_properties SET description = 'Folder for uploaded pictures (absolute path in production, e.g. /var/lib/dogworld/media)'
 WHERE prop_key = 'dogworld.media-dir';

-- 8. Rough locations for the V1 listings --------------------------------------------------------------------

-- The centre of each place's area, read off a map on 2026-12-15, so "nearest first" and the map work before
-- anyone has checked exact addresses. details.location_approx tells the page to say "approximate location" and
-- to give directions by name and address instead of by these points.
UPDATE place p SET latitude = v.lat, longitude = v.lng,
       details = p.details || '{"location_approx": "true"}'
  FROM (VALUES
    ('govt-vet-queens-road', 12.9846, 77.5983),
    ('vet-college-hebbal', 13.0336, 77.5867),
    ('cupa-rt-nagar', 13.0207, 77.5946),
    ('cupa-rescue-hebbal', 13.0352, 77.5883),
    ('charlies-care', 13.1235, 77.6337),
    ('vosd', 12.9605, 77.6467),
    ('praana', 12.9667, 77.716),
    ('pfa-kengeri', 12.9123, 77.4875),
    ('karuna', 13.034, 77.59),
    ('cartman', 12.9338, 77.6213),
    ('alai', 13.0283, 77.6403),
    ('lets-live-together', 13.0618, 77.586),
    ('mylos-rescue', 12.88, 77.628),
    ('krupa', 12.914, 77.492),
    ('cessna-domlur', 12.9611, 77.6388),
    ('renee-jp-nagar', 12.879, 77.577),
    ('jeeva-jp-nagar', 12.9077, 77.587),
    ('sanchu-koramangala', 12.9333, 77.628),
    ('papas-lifeline', 12.9195, 77.5937),
    ('lucky-paws', 12.846, 77.663),
    ('advitha', 12.852, 77.665),
    ('sudheeksha', 13.1007, 77.5963),
    ('rmv-clinic', 13.033, 77.568),
    ('bangalore-pet-hospital', 12.953, 77.752),
    ('dr-santa', 12.99, 77.733)
  ) AS v (slug, lat, lng)
 WHERE p.slug = v.slug AND p.deleted_at IS NULL;
