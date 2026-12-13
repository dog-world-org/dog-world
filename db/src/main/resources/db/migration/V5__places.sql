-- Vets, rescue groups, ambulances, shelters, helplines and more: one table with a type (project rule 7).
CREATE TABLE place (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    type          text             NOT NULL CHECK (type IN
                      ('HOSPITAL', 'CLINIC', 'RESCUE', 'AMBULANCE', 'SHELTER', 'HELPLINE', 'NGO', 'FEEDING_SPOT')),
    slug          text             NOT NULL UNIQUE,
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
    -- note, source_url and other facts that depend on the type
    details       jsonb            NOT NULL DEFAULT '{}',
    verified      boolean          NOT NULL DEFAULT false,
    verified_at   timestamptz,
    verified_by   text,
    verify_method text,
    created_at    timestamptz      NOT NULL DEFAULT now(),
    updated_at    timestamptz      NOT NULL DEFAULT now(),
    CHECK (NOT verified OR (verified_at IS NOT NULL AND verified_by IS NOT NULL))
);

CREATE INDEX place_type_city_idx ON place (type, city) WHERE status = 'PUBLISHED';

-- Public government numbers. Nobody at Dog World has called them yet, so they are marked unverified and
-- shown with their source.
INSERT INTO place (type, slug, name, status, city, phones, is_24x7, details) VALUES
    ('HELPLINE', 'karnataka-1962', 'Karnataka animal health helpline (mobile vet units)', 'PUBLISHED', NULL,
     '{1962}', false,
     '{"note": "State service for mobile veterinary care. Mostly used for farm animals; ask whether they can attend your case.",
       "source_url": "https://www.deccanherald.com/india/karnataka/bengaluru/state-s-1962-helpline-treats-5-lakh-animals-in-19-months-3444517"}'),
    ('HELPLINE', 'gba-1533', 'Greater Bengaluru Authority civic helpline', 'PUBLISHED', 'Bengaluru',
     '{1533}', false,
     '{"note": "City complaints, including injured or sick street animals.",
       "source_url": "https://www.deccanherald.com/india/karnataka/bengaluru/1533-helpline-to-address-community-animal-issues-3355500"}'),
    ('HELPLINE', 'india-112', 'National emergency number (police)', 'PUBLISHED', NULL,
     '{112}', true,
     '{"note": "For cruelty to an animal happening now, or if a person is in danger.",
       "source_url": "https://112.gov.in"}');

-- Made-up rows for development. They are unverified, so they stay hidden unless
-- dogworld.emergency.show-unverified is true. The phone numbers reach nobody.
INSERT INTO place (type, slug, name, status, city, area, address, latitude, longitude, phones, is_24x7, hours) VALUES
    ('HOSPITAL', 'sample-hospital', 'SAMPLE 24x7 Animal Hospital (not real)', 'PUBLISHED', 'Bengaluru',
     'Sample area', 'Sample address', 12.9716, 77.5946, '{0000000000}', true, '{}'),
    ('CLINIC', 'sample-clinic', 'SAMPLE Day Clinic (not real)', 'PUBLISHED', 'Bengaluru',
     'Sample area', 'Sample address', 12.9352, 77.6245, '{0000000000}', false,
     '{"mon": [["09:00", "21:00"]], "tue": [["09:00", "21:00"]], "wed": [["09:00", "21:00"]],
       "thu": [["09:00", "21:00"]], "fri": [["09:00", "21:00"]], "sat": [["09:00", "21:00"]]}'),
    ('RESCUE', 'sample-rescue', 'SAMPLE Rescue Group (not real)', 'PUBLISHED', 'Bengaluru',
     'Sample area', NULL, NULL, NULL, '{0000000000}', false, '{}');
