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

    @Select("""
            SELECT name
            FROM department_dictionary
            WHERE id = #{id} AND status = 1
            """)
    String findEnabledDepartmentName(@Param("id") String id);

    @Select("""
            SELECT id
            FROM department_dictionary
            WHERE name = #{name} AND status = 1
            """)
    String findEnabledDepartmentId(@Param("name") String name);

    @Select("""
            SELECT name
            FROM department_dictionary
            WHERE id = #{id}
            """)
    String findDepartmentName(@Param("id") String id);

    @Select("""
            SELECT name
            FROM major_dictionary
            WHERE id = #{id} AND department_id = #{departmentId} AND status = 1
            """)
    String findEnabledMajorName(@Param("id") String id, @Param("departmentId") String departmentId);

    @Select("""
            SELECT name
            FROM major_dictionary
            WHERE id = #{id}
            """)
    String findMajorName(@Param("id") String id);

    @Select("""
            SELECT id
            FROM major_class_dictionary
            WHERE major_id = #{majorId} AND class_number = #{classNumber} AND status = 1
            """)
    String findEnabledClassId(@Param("majorId") String majorId, @Param("classNumber") String classNumber);

    @Select("""
            SELECT class_number
            FROM major_class_dictionary
            WHERE id = #{id} AND major_id = #{majorId} AND status = 1
            """)
    String findEnabledClassNumber(@Param("id") String id, @Param("majorId") String majorId);

    @Select("""
            SELECT class_number
            FROM major_class_dictionary
            WHERE id = #{id} AND major_id = #{majorId}
            """)
    String findClassNumber(@Param("id") String id, @Param("majorId") String majorId);
}
