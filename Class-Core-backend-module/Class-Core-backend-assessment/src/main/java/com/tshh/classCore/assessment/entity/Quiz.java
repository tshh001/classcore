package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 课程测验安排、开放时间、作答限制和成绩公布状态。
 */
@Data
@TableName("quiz")
public class Quiz {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 测验所属课程 id。 */
    private String courseId;
    /** 测验使用的试卷 id。 */
    private String paperId;
    /** 测验标题。 */
    private String title;
    /** 允许开始作答的时间。 */
    private LocalDateTime startsAt;
    /** 测验关闭时间。 */
    private LocalDateTime endsAt;
    /** 学生开始后可用的答题分钟数。 */
    private Integer durationMinutes;
    /** 每名学生最多允许作答的次数。 */
    private Integer maxAttempts;
    /** 测验草稿、发布、进行中或结束状态。 */
    private String status;
    /** 教师是否已向学生公布成绩。 */
    private Boolean resultsPublished;
    /** 教师是否允许学生在本测验中使用 AI 辅助。 */
    private Boolean aiEnabled;
    /** 教师是否允许学生在截止后或结束后补交作答。 */
    private Boolean allowLateSubmission;
    /** 管理员提前结束活动的原因。 */
    private String closeReason;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
}
