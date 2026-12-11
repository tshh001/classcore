package com.tshh.classCore.discussion.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tshh.classCore.discussion.entity.DiscussionPostLike;
import org.apache.ibatis.annotations.Mapper;

/** Composite-key operations must be defined explicitly. */
@Mapper
public interface DiscussionPostLikeMapper extends BaseMapper<DiscussionPostLike> {
}
