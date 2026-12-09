package com.tshh.classCore.vote.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("vote")
public class Vote {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String courseId;
    private String title;
    private String selectionMode;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
    private String status;
    private LocalDateTime createdAt;
}
