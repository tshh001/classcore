package com.tshh.classCore.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("course_join_application")
public class CourseJoinApplication {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String courseId;
    private String userId;
    private String status;
    private String reason;
    private LocalDateTime createdAt;
    private LocalDateTime reviewedAt;
    private String reviewerId;
}
