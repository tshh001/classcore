package com.tshh.auth.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import cn.dev33.satoken.util.SaResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "健康检查", description = "服务可用性检查")
@RestController
public class HealthController {

    @GetMapping("/health")
    public SaResult health() {
        return SaResult.ok();
    }
}
