package com.tshh.classCore.discussion.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("discussion")
public class Discussion {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String courseId;
    private String title;
    private String requirement;
    private Boolean anonymousEnabled;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
    private String status;
    private Boolean pinned;
    private LocalDateTime createdAt;
}
