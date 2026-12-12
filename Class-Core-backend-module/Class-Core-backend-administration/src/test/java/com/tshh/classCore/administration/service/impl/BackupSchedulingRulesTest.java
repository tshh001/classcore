package com.tshh.classCore.administration.service.impl;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BackupSchedulingRulesTest {
    @Test
    void reportsTheNextCronFireWhenItIsDue() {
        LocalDateTime lastEvaluation = LocalDateTime.of(2026, 12, 12, 1, 59, 0);
        LocalDateTime now = LocalDateTime.of(2026, 12, 12, 2, 0, 5);

        assertEquals(LocalDateTime.of(2026, 12, 12, 2, 0, 0),
                BackupSchedulingRules.nextDueAt("0 0 2 * * *", lastEvaluation, now));
    }

    @Test
    void doesNotReportFutureOrAlreadyEvaluatedCronFires() {
        LocalDateTime lastEvaluation = LocalDateTime.of(2026, 12, 12, 2, 0, 1);
        LocalDateTime now = LocalDateTime.of(2026, 12, 12, 2, 0, 5);

        assertNull(BackupSchedulingRules.nextDueAt("0 0 2 * * *", lastEvaluation, now));
    }

    @Test
    void rejectsUnsupportedCronExpressions() {
        assertThrows(IllegalArgumentException.class,
                () -> BackupSchedulingRules.nextDueAt("0 2 * * *",
                        LocalDateTime.now(), LocalDateTime.now()));
    }
}
