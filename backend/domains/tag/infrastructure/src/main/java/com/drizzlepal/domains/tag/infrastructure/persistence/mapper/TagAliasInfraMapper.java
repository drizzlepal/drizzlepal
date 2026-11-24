package com.drizzlepal.domains.tag.infrastructure.persistence.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagAliasInfraDataObj;

public interface TagAliasInfraMapper extends InfrastructureMapper<TagAliasInfraDataObj> {
    /** 按标签ID删除。 */

    @Delete("DELETE FROM tag.tag_alias WHERE tag_id = #{tagId}")
    int deleteByTagId(@Param("tagId") String tagId);
    /** 按标签ID查询别名列表。 */

    @Select("SELECT alias FROM tag.tag_alias WHERE tag_id = #{tagId} ORDER BY created_at")
    List<String> selectAliasesByTagId(@Param("tagId") String tagId);

    /**
     * 按标签 ID 列表批量查询别名关联。
     *
     * @param tagIds 标签 ID 列表（非空）
     * @return 别名关联列表
     */
    @Select("""
            <script>
            SELECT tag_id, alias, created_at FROM tag.tag_alias WHERE tag_id IN
            <foreach collection="tagIds" item="tagId" open="(" separator="," close=")">#{tagId}</foreach>
            ORDER BY created_at
            </script>
            """)
    List<TagAliasInfraDataObj> selectByTagIds(@Param("tagIds") List<String> tagIds);

    /** 插入记录（忽略冲突）。 */
    @Insert("""
            INSERT INTO tag.tag_alias (tag_id, alias, created_at)
            VALUES (#{tagId}, #{alias}, CURRENT_TIMESTAMP) ON CONFLICT DO NOTHING""")
    int insertIgnore(@Param("tagId") String tagId, @Param("alias") String alias);
    /** 按别名查询标签ID。 */

    @Select("SELECT tag_id FROM tag.tag_alias WHERE alias = #{alias} LIMIT 1")
    String selectTagIdByAlias(@Param("alias") String alias);
    /** 按别名统计数量。 */

    @Select("SELECT COUNT(1) FROM tag.tag_alias WHERE alias = #{alias}")
    long countByAlias(@Param("alias") String alias);

}
