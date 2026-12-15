-- The legal help page puts NALSA's national helpline first in colour: a flag, not a rename or a new order.
UPDATE place SET details = details || '{"primary": "true"}'
 WHERE slug = 'nalsa-15100' AND deleted_at IS NULL;
