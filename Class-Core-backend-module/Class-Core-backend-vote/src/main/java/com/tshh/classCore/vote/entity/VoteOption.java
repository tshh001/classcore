package com.tshh.classCore.vote.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;

@Data
@TableName("vote_option")
public class VoteOption {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String voteId;
    private String content;
    private Integer sortOrder;
}
