package com.tshh.classCore.common.util;

import jakarta.servlet.http.HttpServletRequest;

public final class IpUtil {

    private static final String UNKNOWN = "unknown";

    private IpUtil() {
    }

    public static String getRealIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }

        String ip = firstValidIp(request.getHeader("X-Forwarded-For"));
        if (ip != null) {
            return normalizeLocalhost(ip);
        }

        ip = firstValidIp(request.getHeader("X-Real-IP"));
        if (ip != null) {
            return normalizeLocalhost(ip);
        }

        ip = firstValidIp(request.getHeader("Proxy-Client-IP"));
        if (ip != null) {
            return normalizeLocalhost(ip);
        }

        ip = firstValidIp(request.getHeader("WL-Proxy-Client-IP"));
        if (ip != null) {
            return normalizeLocalhost(ip);
        }

        ip = firstValidIp(request.getHeader("HTTP_CLIENT_IP"));
        if (ip != null) {
            return normalizeLocalhost(ip);
        }

        ip = firstValidIp(request.getHeader("HTTP_X_FORWARDED_FOR"));
        if (ip != null) {
            return normalizeLocalhost(ip);
        }

        return normalizeLocalhost(request.getRemoteAddr());
    }

    private static String firstValidIp(String ipHeader) {
        if (ipHeader == null || ipHeader.isBlank() || UNKNOWN.equalsIgnoreCase(ipHeader)) {
            return null;
        }

        String[] parts = ipHeader.split(",");
        for (String part : parts) {
            if (part == null) {
                continue;
            }
            String ip = part.trim();
            if (!ip.isEmpty() && !UNKNOWN.equalsIgnoreCase(ip)) {
                return ip;
            }
        }
        return null;
    }

    private static String normalizeLocalhost(String ip) {
        if (ip == null) {
            return null;
        }
        if ("0:0:0:0:0:0:0:1".equals(ip)) {
            return "127.0.0.1";
        }
        return ip;
    }
}
