BEGIN;
SET LOCAL search_path = public;

ALTER TABLE photos ADD COLUMN IF NOT EXISTS owner_id bigint REFERENCES app_users(id);
ALTER TABLE photos ADD COLUMN IF NOT EXISTS deleted_at timestamp;
UPDATE photos p SET owner_id = a.owner_id FROM albums a WHERE p.album_id = a.id AND p.owner_id IS NULL;
ALTER TABLE photos ALTER COLUMN owner_id SET NOT NULL;
ALTER TABLE photos ALTER COLUMN album_id DROP NOT NULL;
CREATE INDEX IF NOT EXISTS idx_photos_trash ON photos(owner_id, deleted_at);
CREATE INDEX IF NOT EXISTS idx_photos_deleted_at ON photos(deleted_at) WHERE deleted_at IS NOT NULL;

COMMIT;
