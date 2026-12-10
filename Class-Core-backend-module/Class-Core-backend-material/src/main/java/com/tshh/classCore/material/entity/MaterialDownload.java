package com.tshh.classCore.material.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 用户下载课程资料的行为记录。
 */
@Data
@TableName("material_download")
public class MaterialDownload {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 被下载的资料 id。 */
    private String materialId;
    /** 执行下载的用户 id。 */
    private String userId;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
}
