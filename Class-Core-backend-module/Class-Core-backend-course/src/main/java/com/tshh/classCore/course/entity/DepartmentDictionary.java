package com.tshh.classCore.course.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("department_dictionary")
public class DepartmentDictionary {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String name;
    private Integer status;
    private Integer sortOrder;
}
