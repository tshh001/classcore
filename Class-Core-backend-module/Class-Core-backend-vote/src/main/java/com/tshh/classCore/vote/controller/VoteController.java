package com.tshh.classCore.vote.controller;


import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import com.tshh.classCore.vote.entity.dto.VoteDtos.*;
import com.tshh.classCore.vote.service.VoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;


import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 投票接口契约；实现时需校验课程成员、活动状态及重复提交。
 */
@Tag(name = "课堂投票", description = "投票发布、选票提交、关闭与结果查询")
@RestController
@RequiredArgsConstructor
public class VoteController {
    private final VoteService voteService;


    @GetMapping("/courses/{courseId}/votes")
    public SaResult votes(@PathVariable("courseId") String courseId,
                                    @Valid @ModelAttribute PageEntity<?> pageBean,
                                    @RequestParam(value = "status", required = false) String status) {
        return voteService.votes(courseId, pageBean.getPageNum(), pageBean.getPageSize(), status);
    }

    @PostMapping(value = "/courses/{courseId}/votes", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult create(@PathVariable("courseId") String courseId, @RequestBody VoteInput request) {
        return voteService.create(courseId, request);
    }

    @PostMapping("/votes/{voteId}/publish")
    public SaResult publish(@PathVariable("voteId") String voteId) {
        return voteService.publish(voteId);
    }

    @PostMapping("/votes/{voteId}/close")
    public SaResult close(@PathVariable("voteId") String voteId) {
        return voteService.close(voteId);
    }

    @GetMapping("/votes/{voteId}")
    public SaResult detail(@PathVariable("voteId") String voteId) {
        return voteService.detail(voteId);
    }

    @PostMapping(value = "/votes/{voteId}/ballots", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult vote(@PathVariable("voteId") String voteId, @RequestBody Ballot request) {
        return voteService.vote(voteId, request);
    }

    @GetMapping("/votes/{voteId}/ballots/mine")
    public SaResult myBallot(@PathVariable("voteId") String voteId) {
        return voteService.myBallot(voteId);
    }

    @GetMapping("/votes/{voteId}/results")
    public SaResult results(@PathVariable("voteId") String voteId) {
        return voteService.results(voteId);
    }
}
