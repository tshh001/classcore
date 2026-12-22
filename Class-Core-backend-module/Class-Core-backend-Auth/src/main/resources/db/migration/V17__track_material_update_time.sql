ALTER TABLE material
    ADD COLUMN updated_at DATETIME NULL;

UPDATE material
SET updated_at = created_at
WHERE updated_at IS NULL;

ALTER TABLE material
    MODIFY COLUMN updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP;
