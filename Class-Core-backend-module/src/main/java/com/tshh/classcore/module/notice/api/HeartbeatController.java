package com.tshh.classcore.module.notice.api;

import cn.dev33.satoken.stp.StpUtil;
import com.tshh.classcore.module.notice.service.NoticeService;
import com.tshh.classCore.common.exception.BusinessException;
import com.tshh.classCore.common.result.BaseResultCode;
import com.tshh.classCore.common.result.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/heartbeat")
public class HeartbeatController {

    private final NoticeService noticeService;

    public HeartbeatController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    @GetMapping
    public Result<HeartbeatResponse> heartbeat(@RequestParam(defaultValue = "20") int limit) {
        StpUtil.checkLogin();
        if (limit < 1 || limit > 100) {
            throw new BusinessException(BaseResultCode.BAD_REQUEST);
        }

        StpUtil.updateLastActiveToNow();
        long studentId = StpUtil.getLoginIdAsLong();
        List<NoticeService.Notice> notices = noticeService.findPending(studentId, limit);
        return Result.success(new HeartbeatResponse(Instant.now(), notices));
    }

    public record HeartbeatResponse(Instant serverTime, List<NoticeService.Notice> pendingNotices) {
    }
}
