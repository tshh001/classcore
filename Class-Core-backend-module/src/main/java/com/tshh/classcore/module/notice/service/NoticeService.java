package com.tshh.classcore.module.notice.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;

import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class NoticeService {

    private static final RowMapper<Notice> NOTICE_ROW_MAPPER = (resultSet, rowNumber) ->
            new Notice(
                    resultSet.getLong("id"),
                    resultSet.getString("title"),
                    resultSet.getString("content"),
                    resultSet.getTimestamp("created_at").toLocalDateTime()
            );

    private final JdbcTemplate jdbcTemplate;

    public NoticeService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Notice> findPending(long studentId, int limit) {
        return jdbcTemplate.query("""
                SELECT id, title, content, created_at
                FROM student_notice
                WHERE student_id = ? AND acknowledged_at IS NULL
                ORDER BY id ASC
                LIMIT ?
                """, NOTICE_ROW_MAPPER, studentId, limit);
    }

    public int acknowledge(long studentId, List<Long> noticeIds) {
        if (noticeIds.isEmpty()) {
            return 0;
        }
        String placeholders = String.join(",", java.util.Collections.nCopies(noticeIds.size(), "?"));
        Object[] parameters = new Object[noticeIds.size() + 1];
        parameters[0] = studentId;
        for (int i = 0; i < noticeIds.size(); i++) {
            parameters[i + 1] = noticeIds.get(i);
        }
        return jdbcTemplate.update("""
                UPDATE student_notice
                SET acknowledged_at = CURRENT_TIMESTAMP
                WHERE student_id = ? AND acknowledged_at IS NULL AND id IN (
                """ + placeholders + ")", parameters);
    }

    public long publishToStudent(long studentId, String title, String content) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement("""
                    INSERT INTO student_notice (student_id, title, content)
                    VALUES (?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, studentId);
            statement.setString(2, title);
            statement.setString(3, content);
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return Objects.requireNonNull(key, "Database did not return a notice id").longValue();
    }

    public record Notice(long id, String title, String content, LocalDateTime createdAt) {
    }
}
