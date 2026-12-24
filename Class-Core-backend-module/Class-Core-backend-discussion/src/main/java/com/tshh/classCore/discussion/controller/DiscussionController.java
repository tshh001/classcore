package com.tshh.classCore.discussion.controller;


import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import com.tshh.classCore.discussion.entity.dto.DiscussionDtos.*;
import com.tshh.classCore.discussion.entity.Discussion;
import com.tshh.classCore.discussion.entity.DiscussionPost;
import com.tshh.classCore.discussion.entity.ContentReport;
import com.tshh.classCore.discussion.service.DiscussionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;


import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 研讨接口契约；实现时需按课程成员和匿名身份规则过滤响应。
 */
@Tag(name = "课堂研讨", description = "研讨主题、发言、回复、点赞、置顶与举报")
@RestController
@RequiredArgsConstructor
public class DiscussionController {
    private final DiscussionService discussionService;


    @GetMapping("/courses/{courseId}/discussions")
    public SaResult list(@PathVariable("courseId") String courseId,
                                       @Valid @ModelAttribute PageEntity<?> pageBean,
                                       @RequestParam(value = "status", required = false) String status) {
        return discussionService.list(courseId, pageBean.getPageNum(), pageBean.getPageSize(), status);
    }

    @PostMapping(value = "/courses/{courseId}/discussions", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult create(@PathVariable("courseId") String courseId, @RequestBody Discussion request) {
        return discussionService.create(courseId, request);
    }

    @GetMapping("/discussions/{discussionId}")
    public SaResult detail(@PathVariable("discussionId") String discussionId) {
        return discussionService.detail(discussionId);
    }

    @PutMapping(value = "/discussions/{discussionId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult update(@PathVariable("discussionId") String discussionId, @RequestBody Discussion request) {
        return discussionService.update(discussionId, request);
    }

    @PostMapping("/discussions/{discussionId}/publish")
    public SaResult publish(@PathVariable("discussionId") String discussionId) {
        return discussionService.publish(discussionId);
    }

    @PostMapping("/discussions/{discussionId}/close")
    public SaResult close(@PathVariable("discussionId") String discussionId) {
        return discussionService.close(discussionId);
    }

    @PutMapping(value = "/discussions/{discussionId}/pin", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult pinDiscussion(@PathVariable("discussionId") String discussionId, @RequestBody Discussion request) {
        return discussionService.pinDiscussion(discussionId, request);
    }

    @DeleteMapping("/discussions/{discussionId}")
    public SaResult delete(@PathVariable("discussionId") String discussionId) {
        return discussionService.delete(discussionId);
    }

    @GetMapping("/discussions/{discussionId}/posts")
    public SaResult posts(@PathVariable("discussionId") String discussionId,
                                   @Valid @ModelAttribute PageEntity<?> pageBean) {
        return discussionService.posts(discussionId, pageBean.getPageNum(), pageBean.getPageSize());
    }

    @PostMapping(value = "/discussions/{discussionId}/posts", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult post(@PathVariable("discussionId") String discussionId, @RequestBody DiscussionPost request) {
        return discussionService.post(discussionId, request);
    }

    @PutMapping(value = "/discussion-posts/{postId}/like", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult like(@PathVariable("postId") String postId, @RequestBody Like request) {
        return discussionService.like(postId, request);
    }

    @PutMapping(value = "/discussion-posts/{postId}/pin", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult pinPost(@PathVariable("postId") String postId, @RequestBody DiscussionPost request) {
        return discussionService.pinPost(postId, request);
    }

    @GetMapping("/discussions/{discussionId}/report")
    public SaResult report(@PathVariable("discussionId") String discussionId) {
        return discussionService.report(discussionId);
    }

    @PostMapping(value = "/content-reports", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult reportContent(@RequestBody ContentReport request) {
        return discussionService.reportContent(request);
    }
}
