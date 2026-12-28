package com.tshh.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 系统用户与登录账户；账号只保存密码哈希，不保存明文密码。
 */
@Data
@TableName("sys_user")
public class SysUser {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 登录账号，必须唯一。 */
    private String account;
    /** 单向哈希后的密码；不得保存或返回明文密码。 */
    private String passwordHash;
    /** 用户显示姓名。 */
    private String name;
    /** 账号状态；用于启用或停用登录，具体编码需与用户状态约定一致。 */
    private Integer status;
    /** 用户所属院系或部门名称。 */
    private String department;
    private String departmentId;
    private String majorId;
    private String classId;
    private String classNumber;
    /** 用户职称或岗位名称。 */
    private String title;
    /** 学生所属班级名称。 */
    private String className;
    /** 用户联系方式；按权限限制展示。 */
    private String contact;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
    /** 记录最后更新时间。 */
    private LocalDateTime updatedAt;
    private LocalDateTime profileCompletedAt;
    private LocalDateTime profileLastEditAt;
}
