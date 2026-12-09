package com.tshh.classCore.vote.service.impl;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import com.tshh.classCore.vote.entity.dto.VoteDtos.*;
import com.tshh.classCore.vote.service.VoteService;
import com.tshh.classCore.common.exception.FeatureNotImplementedException;
import org.springframework.stereotype.Service;

@Service
public class VoteServiceImpl implements VoteService {
    @Override
    public SaResult votes(String courseId, Long pageNum, Long pageSize, String status) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult create(String courseId, VoteInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult publish(String voteId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult close(String voteId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult detail(String voteId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult vote(String voteId, Ballot request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult results(String voteId) {
        throw new FeatureNotImplementedException();
    }
}
