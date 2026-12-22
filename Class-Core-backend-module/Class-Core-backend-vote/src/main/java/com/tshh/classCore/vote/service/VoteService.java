package com.tshh.classCore.vote.service;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import com.tshh.classCore.vote.entity.dto.VoteDtos.*;

/**
 * 投票生命周期、成员权限、开放时间和每人一次的提交限制。
 * 教师可查看汇总，学生提交后可查看本人选择和票数分布。
 */
public interface VoteService {
    SaResult votes(String courseId, Long pageNum, Long pageSize, String status);

    SaResult create(String courseId, VoteInput request);

    SaResult publish(String voteId);

    SaResult close(String voteId);

    SaResult detail(String voteId);

    SaResult vote(String voteId, Ballot request);

    SaResult myBallot(String voteId);

    SaResult results(String voteId);
}
