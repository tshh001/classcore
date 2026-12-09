package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;

@Data
@TableName("knowledge_point")
public class KnowledgePoint {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String courseId;
    private String name;
    private String parentId;
}
