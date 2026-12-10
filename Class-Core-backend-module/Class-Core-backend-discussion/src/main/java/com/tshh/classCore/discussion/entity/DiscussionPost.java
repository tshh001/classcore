package com.tshh.classCore.discussion.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 研讨主题下的发言和回复；parent_id 指向被回复的发言。
 */
@Data
@TableName("discussion_post")
public class DiscussionPost {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 所属研讨主题的 id。 */
    private String discussionId;
    /** 被回复的发言 id；为空表示主题下的顶层发言。 */
    private String parentId;
    /** 关联用户的 id。 */
    private String userId;
    /** 正文内容。 */
    private String content;
    /** 该条发言是否向其他学生匿名展示。 */
    private Boolean anonymous;
    /** 教师是否置顶该发言。 */
    private Boolean pinned;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
}
