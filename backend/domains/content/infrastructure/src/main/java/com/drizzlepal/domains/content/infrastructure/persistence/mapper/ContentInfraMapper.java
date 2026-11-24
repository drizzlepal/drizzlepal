package com.drizzlepal.domains.content.infrastructure.persistence.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentInfraDataObj;
import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

public interface ContentInfraMapper extends InfrastructureMapper<ContentInfraDataObj> {

    /**
     * 原子自增热度（阅览计数）。
     *
     * <p>只更新 heat_score 一列：不整行保存、不触碰 updated_at/updated_by，避免阅览热路径的写放大，
     * 且 SQL 端自增天然规避并发阅览的丢失更新；只对活跃内容生效（deleted = false）。</p>
     *
     * @param id
     *        内容标识
     * @return 受影响行数（活跃内容存在且未被删除时为 1）
     */
    @Update("""
            update content.content set heat_score = heat_score + 1
            where id = #{id} and deleted = false
            """)
    int incrementHeatScore(@Param("id") String id);

}
