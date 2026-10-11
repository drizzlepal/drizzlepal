package com.drizzlepal.domains.tag.infrastructure.persistence.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagDO;

public interface TagMapper extends InfrastructureMapper<TagDO> {

    @Update("UPDATE tag SET usage_count = #{count} WHERE id = #{id}")
    int updateUsageCount(@Param("id") String id, @Param("count") int count);

}
