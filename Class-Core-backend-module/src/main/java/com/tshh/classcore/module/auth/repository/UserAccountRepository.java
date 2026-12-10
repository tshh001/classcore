package com.tshh.classcore.module.auth.repository;

import com.tshh.classcore.module.auth.platform.PlatformIdentity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class UserAccountRepository {

    private final JdbcTemplate jdbcTemplate;

    public UserAccountRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long findOrCreate(PlatformIdentity identity) {
        jdbcTemplate.update("""
                INSERT IGNORE INTO mini_program_user (platform, platform_subject, union_id)
                VALUES (?, ?, ?)
                """, identity.platform(), identity.subject(), identity.unionId());
        jdbcTemplate.update("""
                UPDATE mini_program_user
                SET union_id = COALESCE(?, union_id), last_login_at = CURRENT_TIMESTAMP
                WHERE platform = ? AND platform_subject = ?
                """, identity.unionId(), identity.platform(), identity.subject());
        return jdbcTemplate.queryForObject("""
                SELECT id FROM mini_program_user
                WHERE platform = ? AND platform_subject = ?
                """, Long.class, identity.platform(), identity.subject());
    }
}
