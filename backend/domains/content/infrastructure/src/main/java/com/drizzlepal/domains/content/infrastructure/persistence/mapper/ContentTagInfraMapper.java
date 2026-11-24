package com.drizzlepal.domains.content.infrastructure.persistence.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentTagRelationInfraDataObj;
import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

@Mapper
public interface ContentTagInfraMapper extends InfrastructureMapper<ContentTagRelationInfraDataObj> {

    /** 插入记录。 */
    @Insert("""
            insert into content.content_tag(content_id, tag_id, created_at)
            values (#{relation.contentId}, #{relation.tagId}, #{relation.createdAt})
            """)
    int insert(@Param("relation") ContentTagRelationInfraDataObj relation);

    /** 批量插入记录（忽略冲突）。 */
    @Insert("""
            <script>
            insert into content.content_tag(content_id, tag_id, created_at) values
            <foreach collection="relations" item="relation" separator=",">
                (#{relation.contentId}, #{relation.tagId}, #{relation.createdAt})
            </foreach>
            on conflict (content_id, tag_id) do nothing
            </script>
            """)
    int insertBatch(@Param("relations") List<ContentTagRelationInfraDataObj> relations);
    /** 按内容ID删除。 */

    @Delete("delete from content.content_tag where content_id = #{contentId}")
    int deleteByContentId(@Param("contentId") String contentId);

    /** 按内容ID删除不在指定标签ID列表内的关联。 */
    @Delete("""
            <script>
            delete from content.content_tag where content_id = #{contentId}
            <if test="tagIds != null and !tagIds.isEmpty()">
                and tag_id not in
                <foreach collection="tagIds" item="tagId" open="(" separator="," close=")">#{tagId}</foreach>
            </if>
            </script>
            """)
    int deleteByContentIdAndTagIdsNotIn(@Param("contentId") String contentId, @Param("tagIds") List<String> tagIds);
    /** 按内容ID查询标签ID列表。 */

    @Select("select tag_id from content.content_tag where content_id = #{contentId} order by created_at")
    List<String> selectTagIdsByContentId(@Param("contentId") String contentId);

    /**
     * 按内容 ID 列表批量查询标签关联。
     *
     * <p>列表页原来对每一行都调一次 {@code selectTagIdsByContentId}，100 行就是 100 次
     * 往返（实测 100 行 851ms、1 行 41ms，成本随行数线性增长）。改成一次 IN 查询后
     * 由调用方在内存里按 contentId 分组。</p>
     *
     * @param contentIds 内容 ID 列表（非空）
     * @return 标签关联列表
     */
    @Select("""
            <script>
            select content_id, tag_id, created_at from content.content_tag where content_id in
            <foreach collection="contentIds" item="contentId" open="(" separator="," close=")">#{contentId}</foreach>
            order by created_at
            </script>
            """)
    List<ContentTagRelationInfraDataObj> selectByContentIds(@Param("contentIds") List<String> contentIds);

    /** 按标签ID列表查询内容ID列表。 */
    @Select("""
            <script>
            select distinct content_id from content.content_tag where tag_id in
            <foreach collection="tagIds" item="tagId" open="(" separator="," close=")">#{tagId}</foreach>
            </script>
            """)
    List<String> selectContentIdsByTagIds(@Param("tagIds") List<String> tagIds);
    /** 按标签ID统计数量。 */

    @Select("select count(*) from content.content_tag where tag_id = #{tagId}")
    long countByTagId(@Param("tagId") String tagId);
    /** 重映射标签ID。 */

    @Update("update content.content_tag set tag_id = #{toTagId} where tag_id = #{fromTagId}")
    int remapTagId(@Param("fromTagId") String fromTagId, @Param("toTagId") String toTagId);

}
