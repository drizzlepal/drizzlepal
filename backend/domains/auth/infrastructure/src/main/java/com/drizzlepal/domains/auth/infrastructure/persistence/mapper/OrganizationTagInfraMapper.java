package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.OrganizationTagRelationInfraDataObj;

@Mapper
public interface OrganizationTagInfraMapper extends InfrastructureMapper<OrganizationTagRelationInfraDataObj> {

    /** 插入记录。 */
    @Insert("""
            insert into auth.organization_tag(organization_id, tag_id, created_at)
            values (#{relation.organizationId}, #{relation.tagId}, #{relation.createdAt})
            """)
    int insert(@Param("relation") OrganizationTagRelationInfraDataObj relation);
    /** 按组织ID删除。 */

    @Delete("delete from auth.organization_tag where organization_id = #{organizationId}")
    int deleteByOrganizationId(@Param("organizationId") String organizationId);
    /** 按组织ID查询标签ID列表。 */

    @Select("select tag_id from auth.organization_tag where organization_id = #{organizationId} order by created_at")
    List<String> selectTagIdsByOrganizationId(@Param("organizationId") String organizationId);

    /** 按标签ID列表查询组织ID列表。 */
    @Select("""
            <script>
            select distinct organization_id from auth.organization_tag where tag_id in
            <foreach collection="tagIds" item="tagId" open="(" separator="," close=")">#{tagId}</foreach>
            </script>
            """)
    List<String> selectOrganizationIdsByTagIds(@Param("tagIds") List<String> tagIds);
    /** 按标签ID统计数量。 */

    @Select("select count(*) from auth.organization_tag where tag_id = #{tagId}")
    long countByTagId(@Param("tagId") String tagId);
    /** 重映射标签ID。 */

    @Update("update auth.organization_tag set tag_id = #{toTagId} where tag_id = #{fromTagId}")
    int remapTagId(@Param("fromTagId") String fromTagId, @Param("toTagId") String toTagId);

}
