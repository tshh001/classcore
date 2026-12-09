package com.tshh.classCore.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;

@Data
@TableName("catalog_item")
public class CatalogItem {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String kind;
    private String name;
    private Integer status;
    private Integer sortOrder;
}
