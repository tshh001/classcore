package com.tshh.auth.service;

import cn.hutool.captcha.CaptchaUtil;
import cn.hutool.captcha.LineCaptcha;
import com.tshh.auth.entity.vo.CaptchaVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class CaptchaService {

    private static final String KEY_PREFIX = "classcore:auth:captcha:";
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
    private final long ttlSeconds;

    public CaptchaService(
            StringRedisTemplate redisTemplate,
            @Value("${classcore.captcha.ttl-seconds:120}") long ttlSeconds
    ) {
        this.redisTemplate = redisTemplate;
        this.ttlSeconds = ttlSeconds;
    }

    public CaptchaVO issue() {
        if (ttlSeconds <= 0) {
            throw new IllegalStateException("classcore.captcha.ttl-seconds must be positive");
        }

        LineCaptcha captcha = CaptchaUtil.createLineCaptcha(140, 48, 4, 35);
        String captchaKey = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(
                KEY_PREFIX + captchaKey,
                captcha.getCode().toLowerCase(Locale.ROOT),
                Duration.ofSeconds(ttlSeconds)
        );
        return new CaptchaVO("data:image/png;base64," + captcha.getImageBase64(), captchaKey);
    }

    public boolean verifyAndConsume(String captchaKey, String captchaCode) {
        if (captchaKey == null || captchaKey.isBlank() || captchaCode == null || captchaCode.isBlank()) {
            return false;
        }
        Long matched = redisTemplate.execute(
                CONSUME_SCRIPT,
                List.of(KEY_PREFIX + captchaKey),
                captchaCode.trim().toLowerCase(Locale.ROOT)
        );
        return Long.valueOf(1).equals(matched);
    }
}
