package com.tshh.auth.service;

import com.tshh.auth.entity.vo.CaptchaVO;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CaptchaServiceTest {

    @SuppressWarnings("unchecked")
    @Test
    void issuesImageCaptchaWithRedisExpiry() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        ValueOperations<String, String> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        CaptchaService service = new CaptchaService(redisTemplate, 90);

        CaptchaVO challenge = service.issue();

        assertTrue(challenge.captchaImg().startsWith("data:image/png;base64,"));
        verify(valueOperations).set(
                eq("classcore:auth:captcha:" + challenge.captchaKey()),
                argThat(answer -> answer.matches("[a-z0-9]{4}")),
                eq(Duration.ofSeconds(90))
        );
    }
}
