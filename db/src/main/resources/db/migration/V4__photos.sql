-- Health Card photos (Rishi, 2026-12-24: "Health Card photos only", kept on the server's own disk).
-- The app checks each photo, makes it smaller and saves a fresh JPEG without the phone's hidden data.

INSERT INTO dog_world_properties (prop_key, prop_value, encrypted, description) VALUES
    ('dogworld.media.longest-side', '1600', false, 'Photos are made smaller to this many pixels on the longest side'),
    ('spring.servlet.multipart.max-file-size', '6MB', false,
     'Largest upload the web server accepts; keep it a little above dogworld.media.max-bytes'),
    ('spring.servlet.multipart.max-request-size', '6MB', false, 'Largest whole upload request');
