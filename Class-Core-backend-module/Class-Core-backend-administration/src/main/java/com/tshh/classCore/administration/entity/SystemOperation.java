package com.tshh.classCore.administration.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 异步系统操作任务及执行结果。
 */
@Data
@TableName("system_operation")
public class SystemOperation {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 系统操作类型，如备份或恢复。 */
    private String type;
    /** 任务排队、运行、成功或失败状态。 */
    private String status;
    /** 任务进度或错误说明。 */
    private String message;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
    /** 操作完成时间；运行中时为空。 */
    private LocalDateTime completedAt;
}
