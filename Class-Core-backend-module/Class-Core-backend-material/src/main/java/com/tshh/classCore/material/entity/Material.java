package com.tshh.classCore.material.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("material")
public class Material {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String courseId;
    private String name;
    private String storageKey;
    private Long size;
    private String contentType;
    private String visibility;
    private Boolean downloadable;
    private LocalDateTime createdAt;
}
