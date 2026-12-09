package com.tshh.classCore.administration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tshh.classCore.administration.entity.AuditLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLog> {
}
