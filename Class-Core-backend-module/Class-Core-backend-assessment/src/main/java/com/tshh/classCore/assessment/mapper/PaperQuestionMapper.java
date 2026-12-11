package com.tshh.classCore.assessment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tshh.classCore.assessment.entity.PaperQuestion;
import org.apache.ibatis.annotations.Mapper;

/** Composite-key operations must be defined explicitly. */
@Mapper
public interface PaperQuestionMapper extends BaseMapper<PaperQuestion> {
}
