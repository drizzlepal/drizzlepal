package com.drizzlepal.domains.tag.infrastructure.persistence.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagCategoryRelInfraDataObj;

public interface TagCategoryRelInfraMapper extends InfrastructureMapper<TagCategoryRelInfraDataObj> {
    /** 按标签ID删除。 */

    @Delete("DELETE FROM tag_category_rel WHERE tag_id = #{tagId}")
    int deleteByTagId(@Param("tagId") String tagId);
    /** 按标签ID查询类别ID列表。 */

    @Select("SELECT category_id FROM tag_category_rel WHERE tag_id = #{tagId} ORDER BY created_at")
    List<String> selectCategoryIdsByTagId(@Param("tagId") String tagId);

    /** 插入记录（忽略冲突）。 */
    @Insert("""
            INSERT INTO tag_category_rel (tag_id, category_id, created_at)
            VALUES (#{tagId}, #{categoryId}, CURRENT_TIMESTAMP) ON CONFLICT DO NOTHING""")
    int insertIgnore(@Param("tagId") String tagId, @Param("categoryId") String categoryId);
    /** 按类别ID查询标签ID列表。 */

    @Select("SELECT DISTINCT tag_id FROM tag_category_rel WHERE category_id = #{categoryId}")
    List<String> selectTagIdsByCategoryId(@Param("categoryId") String categoryId);
    /** 按类别ID统计数量。 */

    @Select("SELECT COUNT(1) FROM tag_category_rel WHERE category_id = #{categoryId}")
    long countByCategoryId(@Param("categoryId") String categoryId);

}
