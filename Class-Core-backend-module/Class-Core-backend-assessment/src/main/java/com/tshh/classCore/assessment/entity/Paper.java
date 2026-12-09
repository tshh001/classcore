package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("paper")
public class Paper {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String ownerId;
    private String name;
    private String status;
    private LocalDateTime createdAt;
}
