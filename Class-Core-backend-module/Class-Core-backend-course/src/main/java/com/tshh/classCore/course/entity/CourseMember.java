package com.tshh.classCore.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 课程与用户的成员关系及成员状态。
 */
@Data
@TableName("course_member")
public class CourseMember {
    /** 所属课程的 id。 */
    private String courseId;
    /** 关联用户的 id。 */
    private String userId;
    /** 成员关系状态，如待生效、有效或已移除。 */
    private String status;
    /** 成员关系建立时间。 */
    private LocalDateTime joinedAt;
}
