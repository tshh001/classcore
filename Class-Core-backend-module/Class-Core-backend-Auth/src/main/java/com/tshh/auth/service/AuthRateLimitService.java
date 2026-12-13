package com.tshh.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class AuthRateLimitService {
    private final StringRedisTemplate redis;

    public boolean allow(String action, String identity, long maximum, Duration window) {
        String key = "classcore:auth:rate:" + action + ":" + hash(identity == null ? "unknown" : identity);
        Long count = redis.opsForValue().increment(key);
        if (count == null) {
            throw new IllegalStateException("Unable to apply authentication rate limit");
        }
        if (count == 1 && !Boolean.TRUE.equals(redis.expire(key, window))) {
            throw new IllegalStateException("Unable to expire authentication rate limit");
        }
        return count <= maximum;
    }

    private String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
