package com.tshh.classCore.administration.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 数据库或文件备份任务及备份文件位置。
 */
@Data
@TableName("backup")
public class Backup {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 备份任务排队、运行、成功或失败状态。 */
    private String status;
    /** 备份文件在存储介质中的内部位置。 */
    private String storageKey;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
    /** 备份完成时间；任务未完成时为空。 */
    private LocalDateTime completedAt;
}
