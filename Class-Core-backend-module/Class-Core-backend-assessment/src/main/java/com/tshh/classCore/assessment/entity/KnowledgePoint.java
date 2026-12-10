package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;

/**
 * 课程知识点及父子层级关系。
 */
@Data
@TableName("knowledge_point")
public class KnowledgePoint {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 知识点所属课程 id。 */
    private String courseId;
    /** 知识点名称。 */
    private String name;
    /** 父知识点 id；为空表示课程知识点树的根节点。 */
    private String parentId;
}
