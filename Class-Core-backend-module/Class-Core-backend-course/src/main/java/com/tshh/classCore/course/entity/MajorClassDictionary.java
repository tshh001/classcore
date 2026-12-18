package com.tshh.classCore.course.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("major_class_dictionary")
public class MajorClassDictionary {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String majorId;
    private String classNumber;
    private Integer status;
    private Integer sortOrder;
}
