ALTER TABLE staff
ADD COLUMN IF NOT EXISTS is_using_default_password BOOLEAN NOT NULL DEFAULT TRUE;

UPDATE staff
SET is_using_default_password = TRUE;
