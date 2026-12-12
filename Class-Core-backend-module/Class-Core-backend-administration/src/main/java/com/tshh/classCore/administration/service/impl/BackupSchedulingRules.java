package com.tshh.classCore.administration.service.impl;

import org.springframework.scheduling.support.CronExpression;

import java.time.LocalDateTime;

final class BackupSchedulingRules {
    private BackupSchedulingRules() {
    }

    static LocalDateTime nextDueAt(String cron, LocalDateTime lastEvaluation, LocalDateTime now) {
        CronExpression expression = CronExpression.parse(cron);
        LocalDateTime next = expression.next(lastEvaluation);
        return next != null && !next.isAfter(now) ? next : null;
    }
}
