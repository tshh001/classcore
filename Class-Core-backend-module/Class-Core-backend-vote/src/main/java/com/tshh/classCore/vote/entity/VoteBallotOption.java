package com.tshh.classCore.vote.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 选票所选的选项；支持一票选择多个选项。
 */
@Data
@TableName("vote_ballot_option")
public class VoteBallotOption {
    /** 该选项所属选票 id。 */
    private String ballotId;
    /** 本张选票选择的选项 id。 */
    private String optionId;
}
