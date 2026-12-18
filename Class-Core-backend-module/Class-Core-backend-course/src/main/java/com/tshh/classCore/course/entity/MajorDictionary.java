package com.tshh.classCore.course.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("major_dictionary")
public class MajorDictionary {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String departmentId;
    private String name;
    private String code;
    private String courseNo;
    private Integer status;
    private Integer sortOrder;
}
