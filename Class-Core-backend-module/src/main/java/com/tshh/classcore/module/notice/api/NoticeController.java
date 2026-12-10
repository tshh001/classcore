package com.tshh.classcore.module.notice.api;

import cn.dev33.satoken.stp.StpUtil;
import com.tshh.classcore.module.notice.service.NoticeService;
import com.tshh.classCore.common.result.Result;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notices")
public class NoticeController {

    private final NoticeService noticeService;

    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    @PostMapping("/acknowledge")
    public Result<AcknowledgeResponse> acknowledge(@Valid @RequestBody AcknowledgeRequest request) {
        StpUtil.checkLogin();
        int acknowledgedCount = noticeService.acknowledge(
                StpUtil.getLoginIdAsLong(),
                request.noticeIds()
        );
        return Result.success(new AcknowledgeResponse(acknowledgedCount));
    }

    public record AcknowledgeRequest(@NotEmpty @Size(max = 100) List<@Positive Long> noticeIds) {
    }

    public record AcknowledgeResponse(int acknowledgedCount) {
    }
}
