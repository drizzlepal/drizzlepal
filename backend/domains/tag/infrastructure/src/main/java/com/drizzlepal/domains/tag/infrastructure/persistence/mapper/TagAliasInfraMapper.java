package com.drizzlepal.domains.tag.infrastructure.persistence.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagAliasInfraDataObj;

public  interface TagAliasInfraMapper extends InfrastructureMapper<TagAliasInfraDataObj> {

    @Delete("DELETE FROM tag_alias WHERE tag_id = #{tagId}")
    int deleteByTagId(@Param("tagId") String tagId);

    @Select("SELECT alias FROM tag_alias WHERE tag_id = #{tagId} ORDER BY created_at")
    List<String> selectAliasesByTagId(@Param("tagId") String tagId);

    @Insert("""
            INSERT INTO tag_alias (tag_id, alias, created_at)
            VALUES (#{tagId}, #{alias}, CURRENT_TIMESTAMP) ON CONFLICT DO NOTHING""")
    int insertIgnore(@Param("tagId") String tagId, @Param("alias") String alias);

    @Select("SELECT tag_id FROM tag_alias WHERE alias = #{alias} LIMIT 1")
    String selectTagIdByAlias(@Param("alias") String alias);

    @Select("SELECT COUNT(1) FROM tag_alias WHERE alias = #{alias}")
    long countByAlias(@Param("alias") String alias);

}
