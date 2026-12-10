package com.tshh.classCore.vote.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 一名用户对一次投票提交的选票。
 */
@Data
@TableName("vote_ballot")
public class VoteBallot {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 选票所属投票 id。 */
    private String voteId;
    /** 提交选票的用户 id；与投票 id 联合唯一，限制一人一票。 */
    private String userId;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
}
