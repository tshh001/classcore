package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("quiz")
public class Quiz {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String courseId;
    private String paperId;
    private String title;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
    private Integer durationMinutes;
    private Integer maxAttempts;
    private String status;
    private Boolean resultsPublished;
    private LocalDateTime createdAt;
}
