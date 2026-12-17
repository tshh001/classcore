package com.tshh.auth.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ProfileCatalogMapper {
    @Select("""
            SELECT COUNT(*)
            FROM catalog_item
            WHERE kind = #{kind} AND name = #{name} AND status = 1
            """)
    int countEnabledItem(@Param("kind") String kind, @Param("name") String name);
}
