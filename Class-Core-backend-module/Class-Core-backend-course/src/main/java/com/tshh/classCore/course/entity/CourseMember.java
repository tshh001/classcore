package com.tshh.classCore.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("course_member")
public class CourseMember {
    private String courseId;
    private String userId;
    private String status;
    private LocalDateTime joinedAt;
}
