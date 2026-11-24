package com.drizzlepal.domains.tag.infrastructure.persistence.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagInfraDataObj;

public interface TagInfraMapper extends InfrastructureMapper<TagInfraDataObj> {
    /** 更新使用次数。 */

    @Update("UPDATE tag.tag SET usage_count = #{count} WHERE id = #{id}")
    int updateUsageCount(@Param("id") String id, @Param("count") int count);

}
