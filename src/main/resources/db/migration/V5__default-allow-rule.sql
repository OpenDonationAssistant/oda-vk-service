UPDATE reward
SET allow_rule = '{"mode":"all","roles":[],"users":[],"excludedUsers":[]}'::jsonb
WHERE allow_rule IS NULL;

ALTER TABLE reward
  ALTER COLUMN allow_rule SET DEFAULT '{"mode":"all","roles":[],"users":[],"excludedUsers":[]}'::jsonb;

ALTER TABLE reward
  ALTER COLUMN allow_rule SET NOT NULL;
