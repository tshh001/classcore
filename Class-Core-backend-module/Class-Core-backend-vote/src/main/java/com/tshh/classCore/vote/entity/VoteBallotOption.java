package com.tshh.classCore.vote.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("vote_ballot_option")
public class VoteBallotOption {
    private String ballotId;
    private String optionId;
}
