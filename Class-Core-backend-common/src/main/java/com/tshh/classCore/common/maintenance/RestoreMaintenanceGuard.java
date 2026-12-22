package com.tshh.classCore.common.maintenance;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;

@Component
public class RestoreMaintenanceGuard {
    private static final int SINGLETON_ID = 1;

    private final JdbcTemplate jdbcTemplate;

    public RestoreMaintenanceGuard(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean acquireWrite() {
        return jdbcTemplate.update("""
                UPDATE system_maintenance
                SET active_writes = active_writes + 1, updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND maintenance_enabled = FALSE
                """, SINGLETON_ID) == 1;
    }

    public void releaseWrite() {
        if (jdbcTemplate.update("""
                UPDATE system_maintenance
                SET active_writes = active_writes - 1, updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND active_writes > 0
                """, SINGLETON_ID) != 1) {
            throw new IllegalStateException("Unable to release the active write lease");
        }
    }

    public boolean beginMaintenance(String operationId) {
        if (operationId == null || operationId.isBlank()) {
            throw new IllegalArgumentException("Restore operation id is required");
        }
        return jdbcTemplate.update("""
                UPDATE system_maintenance
                SET maintenance_enabled = TRUE, operation_id = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND maintenance_enabled = FALSE
                """, operationId, SINGLETON_ID) == 1;
    }

    public void awaitWritesDrained(String operationId, Duration timeout) throws InterruptedException {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (true) {
            Map<String, Object> state = jdbcTemplate.queryForMap("""
                    SELECT maintenance_enabled, operation_id, active_writes
                    FROM system_maintenance WHERE id = ?
                    """, SINGLETON_ID);
            boolean maintenanceEnabled = enabled(state.get("maintenance_enabled"));
            Object currentOperationId = state.get("operation_id");
            if ((maintenanceEnabled || currentOperationId != null)
                    && !operationId.equals(currentOperationId)) {
                throw new IllegalStateException("Restore maintenance lock is not owned by this operation");
            }
            if (!maintenanceEnabled) {
                if (System.nanoTime() >= deadline) {
                    throw new IllegalStateException("Timed out waiting for restore maintenance to start");
                }
                Thread.sleep(100);
                continue;
            }
            Number activeWrites = (Number) state.get("active_writes");
            if (activeWrites != null && activeWrites.intValue() == 0) return;
            if (System.nanoTime() >= deadline) {
                throw new IllegalStateException("Timed out waiting for active write requests to finish");
            }
            Thread.sleep(100);
        }
    }

    public void endMaintenance(String operationId) {
        if (jdbcTemplate.update("""
                UPDATE system_maintenance
                SET maintenance_enabled = FALSE, operation_id = NULL, updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND maintenance_enabled = TRUE AND operation_id = ?
                """, SINGLETON_ID, operationId) != 1) {
            throw new IllegalStateException("Unable to release the restore maintenance lock");
        }
    }

    private boolean enabled(Object value) {
        return value instanceof Boolean booleanValue
                ? booleanValue
                : value instanceof Number number && number.intValue() != 0;
    }
}
