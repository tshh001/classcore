package com.tshh.classCore.material.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 课程资料元数据；文件内容由服务端文件系统保存。
 */
@Data
@TableName("material")
public class Material {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 资料所属课程 id。 */
    private String courseId;
    /** 资料显示名称。 */
    private String name;
    /** 服务端文件系统中的内部文件键，不是可公开访问的 URL。 */
    private String storageKey;
    /** 文件大小，单位为字节。 */
    private Long size;
    /** 文件 MIME 类型。 */
    private String contentType;
    /** 资料可见范围，如全体课程成员或教师。 */
    private String visibility;
    /** 是否允许下载；为 false 时只能按预设方式查看。 */
    private Boolean downloadable;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
    /** 资料内容或元数据最后更新时间，用于保留期计算。 */
    private LocalDateTime updatedAt;
}
