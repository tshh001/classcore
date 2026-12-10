package com.tshh.classCore.notification.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 面向系统用户展示的公告和有效时间。
 */
@Data
@TableName("announcement")
public class Announcement {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 标题。 */
    private String title;
    /** 正文内容。 */
    private String content;
    /** 公告类别。 */
    private String type;
    /** 是否置顶。 */
    private Boolean pinned;
    /** 公告开始展示时间；为空表示不限制开始时间。 */
    private LocalDateTime startsAt;
    /** 公告停止展示时间；为空表示不限制结束时间。 */
    private LocalDateTime endsAt;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
}
