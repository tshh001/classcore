package com.tshh.classCore.material.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("material_download")
public class MaterialDownload {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String materialId;
    private String userId;
    private LocalDateTime createdAt;
}
