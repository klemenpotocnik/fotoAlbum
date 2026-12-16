BEGIN;
SET LOCAL search_path = public;

ALTER TABLE photos ADD COLUMN IF NOT EXISTS latitude double precision;
ALTER TABLE photos ADD COLUMN IF NOT EXISTS longitude double precision;

COMMIT;
