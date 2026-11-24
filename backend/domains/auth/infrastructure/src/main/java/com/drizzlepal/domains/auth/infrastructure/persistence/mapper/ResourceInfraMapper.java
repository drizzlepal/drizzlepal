package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.ResourceInfraDataObj;

@Mapper
public interface ResourceInfraMapper extends InfrastructureMapper<ResourceInfraDataObj> {
    /** 按标签ID统计数量。 */

    @Select("select count(*) from auth.resources where tag_id = #{tagId} and deleted = false")
    long countByTagId(@Param("tagId") String tagId);
    /** 重映射标签ID。 */

    @Update("update auth.resources set tag_id = #{toTagId} where tag_id = #{fromTagId}")
    int remapTagId(@Param("fromTagId") String fromTagId, @Param("toTagId") String toTagId);

}
