package com.tshh.classcore.module.captcha.service;

import cn.hutool.captcha.CaptchaUtil;
import cn.hutool.captcha.LineCaptcha;
import com.tshh.classcore.module.auth.result.ModuleResultCode;
import com.tshh.classcore.module.captcha.config.CaptchaProperties;
import com.tshh.classCore.common.exception.BusinessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class CaptchaService {

    private static final String KEY_PREFIX = "classcore:captcha:";
    private static final DefaultRedisScript<Long> CONSUME_SCRIPT = new DefaultRedisScript<>("""
            local answer = redis.call('GET', KEYS[1])
            if not answer then
                return 0
            end
            redis.call('DEL', KEYS[1])
            if answer == ARGV[1] then
                return 1
            end
            return 0
            """, Long.class);

    private final StringRedisTemplate redisTemplate;
    private final CaptchaProperties properties;

    public CaptchaService(StringRedisTemplate redisTemplate, CaptchaProperties properties) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
    }

    public CaptchaChallenge issue() {
        if (properties.getTtlSeconds() <= 0) {
            throw new IllegalStateException("classcore.captcha.ttl-seconds must be positive");
        }

        LineCaptcha captcha = CaptchaUtil.createLineCaptcha(140, 48, 4, 35);
        String captchaId = UUID.randomUUID().toString();
        String redisKey = KEY_PREFIX + captchaId;
        redisTemplate.opsForValue().set(
                redisKey,
                captcha.getCode().toLowerCase(Locale.ROOT),
                Duration.ofSeconds(properties.getTtlSeconds())
        );
        return new CaptchaChallenge(
                captchaId,
                "data:image/png;base64," + captcha.getImageBase64(),
                properties.getTtlSeconds()
        );
    }

    public void verifyAndConsume(String captchaId, String answer) {
        if (captchaId == null || captchaId.isBlank() || answer == null || answer.isBlank()) {
            throw new BusinessException(ModuleResultCode.CAPTCHA_INVALID);
        }

        Long matched = redisTemplate.execute(
                CONSUME_SCRIPT,
                List.of(KEY_PREFIX + captchaId),
                answer.trim().toLowerCase(Locale.ROOT)
        );
        if (!Long.valueOf(1).equals(matched)) {
            throw new BusinessException(ModuleResultCode.CAPTCHA_INVALID);
        }
    }

    public record CaptchaChallenge(String captchaId, String imageData, long expiresInSeconds) {
    }
}
