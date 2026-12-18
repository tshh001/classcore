package com.tshh.classCore.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;

/**
 * 可维护的课程分类等通用数据字典条目。
 */
@Data
@TableName("catalog_item")
public class CatalogItem {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 字典类别，用于区分课程分类等条目。 */
    private String kind;
    /** 字典项名称。 */
    private String name;
    @TableField(exist = false)
    private String departmentId;
    @TableField(exist = false)
    private String code;
    @TableField(exist = false)
    private String courseNo;
    /** 当前业务状态；具体状态值由对应业务状态约定定义。 */
    private Integer status;
    /** 同一类别下的展示顺序，数值越小通常越靠前。 */
    private Integer sortOrder;
}
