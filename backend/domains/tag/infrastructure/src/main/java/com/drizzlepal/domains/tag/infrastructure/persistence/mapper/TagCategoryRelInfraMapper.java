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

    @Delete("DELETE FROM tag.tag_category_rel WHERE tag_id = #{tagId}")
    int deleteByTagId(@Param("tagId") String tagId);
    /** 按标签ID查询类别ID列表。 */

    @Select("SELECT category_id FROM tag.tag_category_rel WHERE tag_id = #{tagId} ORDER BY created_at")
    List<String> selectCategoryIdsByTagId(@Param("tagId") String tagId);

    /**
     * 按标签 ID 列表批量查询分类关联。
     *
     * <p>逐标签调用 {@code selectCategoryIdsByTagId} 是 N+1：100 个标签就是 100 次往返。</p>
     *
     * @param tagIds 标签 ID 列表（非空）
     * @return 分类关联列表
     */
    @Select("""
            <script>
            SELECT tag_id, category_id, created_at FROM tag.tag_category_rel WHERE tag_id IN
            <foreach collection="tagIds" item="tagId" open="(" separator="," close=")">#{tagId}</foreach>
            ORDER BY created_at
            </script>
            """)
    List<TagCategoryRelInfraDataObj> selectByTagIds(@Param("tagIds") List<String> tagIds);

    /** 插入记录（忽略冲突）。 */
    @Insert("""
            INSERT INTO tag.tag_category_rel (tag_id, category_id, created_at)
            VALUES (#{tagId}, #{categoryId}, CURRENT_TIMESTAMP) ON CONFLICT DO NOTHING""")
    int insertIgnore(@Param("tagId") String tagId, @Param("categoryId") String categoryId);
    /** 按类别ID查询标签ID列表。 */

    @Select("SELECT DISTINCT tag_id FROM tag.tag_category_rel WHERE category_id = #{categoryId}")
    List<String> selectTagIdsByCategoryId(@Param("categoryId") String categoryId);
    /** 按类别ID统计数量。 */

    @Select("SELECT COUNT(1) FROM tag.tag_category_rel WHERE category_id = #{categoryId}")
    long countByCategoryId(@Param("categoryId") String categoryId);

}
