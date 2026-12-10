package com.tshh.classCore.administration.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 管理员和系统关键操作审计记录。
 */
@Data
@TableName("audit_log")
public class AuditLog {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 执行操作的用户 id；系统任务可为空。 */
    private String userId;
    /** 操作名称或操作类型。 */
    private String type;
    /** 被操作对象类型。 */
    private String targetType;
    /** 被操作对象的业务 id。 */
    private String targetId;
    /** 操作成功或失败结果。 */
    private String result;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
}
