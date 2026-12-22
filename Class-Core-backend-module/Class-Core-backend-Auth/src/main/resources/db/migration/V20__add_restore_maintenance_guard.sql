CREATE TABLE system_maintenance (
    id TINYINT NOT NULL PRIMARY KEY,
    maintenance_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    operation_id VARCHAR(64) NULL,
    active_writes INT UNSIGNED NOT NULL DEFAULT 0,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

INSERT INTO system_maintenance (id, maintenance_enabled, operation_id, active_writes)
VALUES (1, FALSE, NULL, 0);
