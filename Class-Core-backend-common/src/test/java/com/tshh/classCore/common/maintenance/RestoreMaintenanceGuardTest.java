package com.tshh.classCore.common.maintenance;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RestoreMaintenanceGuardTest {

    @Test
    void waitsForMaintenanceTransactionToCommitAndWritesToDrain() throws InterruptedException {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        RestoreMaintenanceGuard guard = new RestoreMaintenanceGuard(jdbcTemplate);
        when(jdbcTemplate.queryForMap(any(String.class), eq(1)))
                .thenReturn(Map.of("maintenance_enabled", false, "active_writes", 1))
                .thenReturn(Map.of("maintenance_enabled", true, "operation_id", "restore-1",
                        "active_writes", 1))
                .thenReturn(Map.of("maintenance_enabled", true, "operation_id", "restore-1",
                        "active_writes", 0));

        assertDoesNotThrow(() -> guard.awaitWritesDrained("restore-1", Duration.ofSeconds(2)));

        verify(jdbcTemplate, org.mockito.Mockito.times(3)).queryForMap(any(String.class), eq(1));
    }
}
