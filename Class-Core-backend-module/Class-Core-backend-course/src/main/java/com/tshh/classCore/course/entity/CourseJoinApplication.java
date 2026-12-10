package com.tshh.classCore.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 用户申请加入课程及审核过程记录。
 */
@Data
@TableName("course_join_application")
public class CourseJoinApplication {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 所属课程的 id。 */
    private String courseId;
    /** 关联用户的 id。 */
    private String userId;
    /** 加入申请状态，如待审核、通过或驳回。 */
    private String status;
    /** 申请人填写的申请说明。 */
    private String reason;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
    /** 教师完成审核的时间。 */
    private LocalDateTime reviewedAt;
    /** 执行审核的教师用户 id。 */
    private String reviewerId;
}
