package com.tshh.classCore.vote.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;

/**
 * 投票活动的候选选项。
 */
@Data
@TableName("vote_option")
public class VoteOption {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 选项所属的投票 id。 */
    private String voteId;
    /** 投票选项文本。 */
    private String content;
    /** 选项显示顺序。 */
    private Integer sortOrder;
}
