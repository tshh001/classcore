package com.tshh.classCore.administration.service.impl;

import com.tshh.classCore.administration.mapper.BackupMapper;
import com.tshh.classCore.administration.mapper.SystemOperationMapper;
import com.tshh.classCore.common.maintenance.RestoreMaintenanceGuard;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.env.Environment;

import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class BackupJobServiceRestoreTest {

    @Test
    void releasesMaintenanceWhenRestoreCannotDrainActiveWrites(@TempDir Path tempDirectory) throws Exception {
        RestoreMaintenanceGuard maintenanceGuard = mock(RestoreMaintenanceGuard.class);
        doThrow(new IllegalStateException("drain timeout")).when(maintenanceGuard)
                .awaitWritesDrained(eq("restore-1"), any(Duration.class));
        BackupJobService service = new BackupJobService(
                mock(BackupMapper.class),
                mock(SystemOperationMapper.class),
                maintenanceGuard,
                mock(Environment.class),
                tempDirectory.toString(),
                "mysql",
                "mysqldump");

        assertDoesNotThrow(() -> service.restoreBackup("backup-1",
                "123e4567-e89b-12d3-a456-426614174000.zip", "restore-1"));

        verify(maintenanceGuard).endMaintenance("restore-1");
    }

    @Test
    void releasesMaintenanceWhenBackupStorageKeyIsInvalid(@TempDir Path tempDirectory) {
        RestoreMaintenanceGuard maintenanceGuard = mock(RestoreMaintenanceGuard.class);
        BackupJobService service = new BackupJobService(
                mock(BackupMapper.class),
                mock(SystemOperationMapper.class),
                maintenanceGuard,
                mock(Environment.class),
                tempDirectory.toString(),
                "mysql",
                "mysqldump");

        assertDoesNotThrow(() -> service.restoreBackup("backup-1", "../escape.zip", "restore-1"));

        verify(maintenanceGuard).endMaintenance("restore-1");
    }
}
