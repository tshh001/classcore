package com.tshh.auth.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final ApiPermissionInterceptor permissionInterceptor;

    public WebConfig(ApiPermissionInterceptor permissionInterceptor) {
        this.permissionInterceptor = permissionInterceptor;
    }

    @Value("${classcore.web.cors.allowed-origins:}")
    private String allowedOrigins;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry
                .addInterceptor(new SaInterceptor(handle -> StpUtil.checkLogin()))
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/health",
                        "/v3/api-docs",
                        "/v3/api-docs/**",
                        "/auth/login",
                        "/auth/wechat/login",
                        "/user/captcha",
                        "/user/register",
                        "/catalog/DEPARTMENT",
                        "/catalog/TITLE",
                        "/catalog/MAJOR",
                        "/catalog/CLASS"
                );
        registry.addInterceptor(permissionInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/health",
                        "/v3/api-docs",
                        "/v3/api-docs/**",
                        "/auth/login",
                        "/auth/wechat/login",
                        "/user/captcha",
                        "/user/register",
                        "/catalog/DEPARTMENT",
                        "/catalog/TITLE",
                        "/catalog/MAJOR",
                        "/catalog/CLASS"
                );
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        String[] origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .filter(origin -> !"*".equals(origin))
                .toArray(String[]::new);
        if (origins.length == 0) {
            return;
        }
        registry.addMapping("/**")
                .allowedOrigins(origins)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("Authorization", "Content-Type", "Accept")
                .maxAge(3600);
    }
}
