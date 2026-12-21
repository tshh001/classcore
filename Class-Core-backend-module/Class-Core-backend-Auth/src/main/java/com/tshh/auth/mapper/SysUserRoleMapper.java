package com.tshh.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tshh.auth.entity.SysUserRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {
    @Select("""
            SELECT EXISTS (
              SELECT 1
            FROM sys_user_role ur
            JOIN sys_role r ON r.id = ur.role_id
            LEFT JOIN sys_role_permission rp ON rp.role_id = ur.role_id
            LEFT JOIN sys_permission p ON p.id = rp.permission_id
            WHERE ur.user_id = #{userId}
              AND (r.code = 'admin' OR p.code = #{permissionCode})
            )
            """)
    boolean hasApiAccess(@Param("userId") String userId,
                         @Param("permissionCode") String permissionCode);
}
