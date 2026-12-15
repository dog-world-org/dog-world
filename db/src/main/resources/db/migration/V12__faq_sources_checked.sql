-- Three FAQ sources were read in full on 2026-12-15 and confirm the points used: the BBMP FAQ and two Deccan Herald articles.
-- Only the PIB press release is still unchecked. The note that the BBMP FAQ was written under the 2001 ABC Rules stays.
UPDATE article SET sources = replace(replace(replace(sources::text,
        'BBMP FAQ on street dogs (undated, written under the 2001 rules; we could not open it to check)',
        'BBMP FAQ on street dogs (undated, written under the 2001 rules)'),
        'Deccan Herald on BBMP''s July 2024 guidelines for pets (we could not open it to check)',
        'Deccan Herald on BBMP''s July 2024 guidelines for pets'),
        'Deccan Herald on protecting community dogs and feeders (we could not open it to check)',
        'Deccan Herald on protecting community dogs and feeders')::jsonb
 WHERE kind = 'FAQ' AND deleted_at IS NULL;
