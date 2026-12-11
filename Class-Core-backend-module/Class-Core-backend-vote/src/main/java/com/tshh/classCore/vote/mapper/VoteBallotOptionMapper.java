package com.tshh.classCore.vote.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tshh.classCore.vote.entity.VoteBallotOption;
import org.apache.ibatis.annotations.Mapper;

/** Composite-key operations must be defined explicitly. */
@Mapper
public interface VoteBallotOptionMapper extends BaseMapper<VoteBallotOption> {
}
