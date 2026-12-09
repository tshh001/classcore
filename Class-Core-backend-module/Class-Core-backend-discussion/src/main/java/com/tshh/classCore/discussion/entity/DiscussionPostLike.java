package com.tshh.classCore.discussion.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("discussion_post_like")
public class DiscussionPostLike {
    private String postId;
    private String userId;
    private LocalDateTime createdAt;
}
