package com.tshh.classcore.module.captcha.service;

import com.tshh.classcore.module.captcha.config.CaptchaProperties;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CaptchaServiceTest {

    @SuppressWarnings("unchecked")
    @Test
    void createsImageAndStoresAnswerWithConfiguredTtl() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        ValueOperations<String, String> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        CaptchaProperties properties = new CaptchaProperties();
        properties.setTtlSeconds(90);

        CaptchaService service = new CaptchaService(redisTemplate, properties);

        CaptchaService.CaptchaChallenge challenge = service.issue();

        assertTrue(challenge.imageData().startsWith("data:image/png;base64,"));
        assertEquals(90, challenge.expiresInSeconds());
        verify(valueOperations).set(
                eq("classcore:captcha:" + challenge.captchaId()),
                argThat(answer -> answer.matches("[a-z0-9]{4}")),
                eq(Duration.ofSeconds(90))
        );
    }
}
