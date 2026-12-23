package com.drizzlepal.domains.tool.infrastructure.persistence.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;
import com.drizzlepal.domains.tool.infrastructure.persistence.dataobject.ToolTagRelationInfraDataObj;

@Mapper
public interface ToolTagInfraMapper extends InfrastructureMapper<Object> {

    /** 插入记录。 */
    @Insert("""
            insert into tool.tool_tag(tool_id, tag_id, created_at)
            values (#{relation.toolId}, #{relation.tagId}, #{relation.createdAt})
            """)
    int insert(@Param("relation") ToolTagRelationInfraDataObj relation);
    /** 按工具ID删除。 */

    @Delete("delete from tool.tool_tag where tool_id = #{toolId}")
    int deleteByToolId(@Param("toolId") String toolId);
    /** 按工具ID查询标签ID列表。 */

    @Select("select tag_id from tool.tool_tag where tool_id = #{toolId} order by created_at")
    List<String> selectTagIdsByToolId(@Param("toolId") String toolId);

    /** 按标签ID列表查询工具ID列表。 */
    @Select("""
            <script>
            select distinct tool_id from tool.tool_tag where tag_id in
            <foreach collection="tagIds" item="tagId" open="(" separator="," close=")">#{tagId}</foreach>
            </script>
            """)
    List<String> selectToolIdsByTagIds(@Param("tagIds") List<String> tagIds);

    /** 按标签ID统计数量。 */
    @Select("""
            select count(*) from tool.tool_tag tt
            join tool.tool t on t.id = tt.tool_id and t.deleted = false
            where tt.tag_id = #{tagId}
            """)
    long countByTagId(@Param("tagId") String tagId);
    /** 重映射标签ID。 */

    @Update("update tool.tool_tag set tag_id = #{toTagId} where tag_id = #{fromTagId}")
    int remapTagId(@Param("fromTagId") String fromTagId, @Param("toTagId") String toTagId);

}
