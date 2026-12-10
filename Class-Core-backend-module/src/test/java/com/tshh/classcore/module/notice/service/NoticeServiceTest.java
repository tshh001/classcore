package com.tshh.classcore.module.notice.service;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NoticeServiceTest {

    @Test
    void acknowledgesOnlyNoticesOwnedByTheCurrentStudent() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.update(contains("student_id = ?"), eq(71L), eq(10L), eq(11L)))
                .thenReturn(2);
        NoticeService service = new NoticeService(jdbcTemplate);

        int acknowledged = service.acknowledge(71L, java.util.List.of(10L, 11L));

        assertEquals(2, acknowledged);
        verify(jdbcTemplate).update(contains("student_id = ?"), eq(71L), eq(10L), eq(11L));
    }
}
