package com.tshh.classCore.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 课程基础信息、负责人、学期、审核状态及加入码。
 */
@Data
@TableName("course")
public class Course {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 名称或显示标题。 */
    private String name;
    /** 六位专业课程号，可由不同教师的不同班级复用。 */
    private String courseNo;
    /** 对应的研究生教育学科专业目录代码。 */
    private String majorCode;
    /** 课程对应的专业班级字典项 id。 */
    private String classId;
    /** 课程所属学期，如 2026-2027-1。 */
    private String semester;
    /** 课程所属院系字典项 id。 */
    private String departmentId;
    /** 课程分类字典项 id。 */
    private String categoryId;
    /** 课程考核方式的说明或编码。 */
    private String assessmentMethod;
    /** 课程负责人对应的用户 id。 */
    private String teacherId;
    /** 课程生命周期状态，如草稿、待审核、已发布或已驳回。 */
    private String status;
    /** 学生申请加入课程时使用的邀请码；应限制可见和访问。 */
    private String joinCode;
    /** 课程审核驳回或处理说明。 */
    private String reviewReason;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
    /** 记录最后更新时间。 */
    private LocalDateTime updatedAt;
}
