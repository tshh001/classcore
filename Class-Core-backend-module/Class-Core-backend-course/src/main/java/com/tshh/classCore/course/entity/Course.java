package com.tshh.classCore.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("course")
public class Course {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String name;
    private String semester;
    private String departmentId;
    private String categoryId;
    private String assessmentMethod;
    private String teacherId;
    private String status;
    private String joinCode;
    private String reviewReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
