-- Articles: the legal FAQ now, first aid and law guides later (the same table, a kind column).
CREATE TABLE article (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kind          text        NOT NULL CHECK (kind IN ('FIRST_AID', 'LAW_GUIDE', 'GENERAL', 'LEGAL_FAQ')),
    slug          text        NOT NULL,
    title         text        NOT NULL,
    summary       text        NOT NULL DEFAULT '',
    -- Plain paragraphs separated by a blank line.
    body_md       text        NOT NULL,
    status        text        NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'IN_REVIEW', 'PUBLISHED', 'ARCHIVED')),
    -- Order on the page.
    position      integer     NOT NULL DEFAULT 0,
    locale        text        NOT NULL DEFAULT 'en',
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

CREATE UNIQUE INDEX article_slug_idx ON article (kind, slug, locale) WHERE deleted_at IS NULL;
CREATE INDEX article_kind_idx ON article (kind, position) WHERE deleted_at IS NULL AND status = 'PUBLISHED';

-- More kinds of listing in the place table: legal aid, lawyers, home groomers, home vets.
ALTER TABLE place DROP CONSTRAINT place_type_check;
ALTER TABLE place ADD CONSTRAINT place_type_check CHECK (type IN
    ('HOSPITAL', 'CLINIC', 'RESCUE', 'AMBULANCE', 'SHELTER', 'HELPLINE', 'NGO', 'FEEDING_SPOT',
     'LEGAL_AID', 'LAWYER', 'GROOMER', 'HOME_VET'));

-- A person (not a business) may be listed only after they agreed, and the date is kept.
-- Lawyers also need their enrolment number: Bar Council Rule 36 bans advocates from soliciting work.
ALTER TABLE place ADD CONSTRAINT person_consent CHECK (
    status <> 'PUBLISHED'
    OR ((type <> 'LAWYER' AND coalesce(details ->> 'individual', 'false') <> 'true')
        OR details ->> 'consent_given_at' IS NOT NULL));
ALTER TABLE place ADD CONSTRAINT lawyer_enrolment CHECK (
    type <> 'LAWYER' OR status <> 'PUBLISHED' OR details ->> 'enrolment_no' IS NOT NULL);
