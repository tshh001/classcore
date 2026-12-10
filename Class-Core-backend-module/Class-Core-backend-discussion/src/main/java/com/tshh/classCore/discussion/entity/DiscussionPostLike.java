package com.tshh.classCore.discussion.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 用户对研讨发言的点赞关系。
 */
@Data
@TableName("discussion_post_like")
public class DiscussionPostLike {
    /** 被点赞的发言 id。 */
    private String postId;
    /** 执行点赞的用户 id。 */
    private String userId;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
}
