ALTER TABLE notifications ADD COLUMN type varchar(255) NOT NULL DEFAULT 'GENERIC';
ALTER TABLE notifications ADD COLUMN variables jsonb NOT NULL DEFAULT '{}'::jsonb;

ALTER TABLE notifications ALTER COLUMN type DROP DEFAULT;
ALTER TABLE notifications ALTER COLUMN variables DROP DEFAULT;
