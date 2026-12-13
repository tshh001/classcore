package com.tshh.auth.service;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthRateLimitServiceTest {

    @SuppressWarnings("unchecked")
    @Test
    void appliesWindowAndStopsRequestsAtTheLimit() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.increment(anyString())).thenReturn(1L, 2L);
        when(redis.expire(anyString(), eq(Duration.ofMinutes(1)))).thenReturn(true);
        AuthRateLimitService service = new AuthRateLimitService(redis);

        assertTrue(service.allow("login", "192.0.2.1", 1, Duration.ofMinutes(1)));
        assertFalse(service.allow("login", "192.0.2.1", 1, Duration.ofMinutes(1)));

        verify(values, times(2)).increment(anyString());
        verify(redis).expire(anyString(), eq(Duration.ofMinutes(1)));
    }
}
