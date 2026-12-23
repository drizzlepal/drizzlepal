package com.drizzlepal.domains.tag.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagCategoryInfraDataObj;

import java.util.List;
import java.util.Set;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface TagCategoryInfraMapper extends InfrastructureMapper<TagCategoryInfraDataObj> {

    /**
     * 获取指定类别及其所有后代类别的 ID 集合（包含自身）。
     * 使用递归 CTE 查询，支持任意深度的层级。
     */
    @Select("""
            WITH RECURSIVE category_tree AS (
                SELECT id FROM tag.tag_category WHERE id = #{categoryId}
                UNION ALL
                SELECT tc.id FROM tag.tag_category tc
                INNER JOIN category_tree ct ON tc.parent_id = ct.id
            )
            SELECT id FROM category_tree
            """)
    Set<String> selectDescendantCategoryIds(@Param("categoryId") String categoryId);
}
