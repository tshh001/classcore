package com.tshh.classCore.vote.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("vote_ballot")
public class VoteBallot {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String voteId;
    private String userId;
    private LocalDateTime createdAt;
}
