package com.tshh.classCore.discussion.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("discussion_post")
public class DiscussionPost {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String discussionId;
    private String parentId;
    private String userId;
    private String content;
    private Boolean anonymous;
    private Boolean pinned;
    private LocalDateTime createdAt;
}
