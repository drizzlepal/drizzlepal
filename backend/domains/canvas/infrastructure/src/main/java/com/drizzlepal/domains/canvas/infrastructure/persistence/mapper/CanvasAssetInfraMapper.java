package com.drizzlepal.domains.canvas.infrastructure.persistence.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.canvas.infrastructure.persistence.dataobject.CanvasAssetInfraDataObj;
import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

/** 画布图片资产 Mapper。 */
public interface CanvasAssetInfraMapper extends InfrastructureMapper<CanvasAssetInfraDataObj> {

    /**
     * 查询未删除资产。
     *
     * @param id 资产 ID
     * @return 资产数据对象
     */
    @Select("select * from canvas.canvas_asset where id = #{id} and deleted = false")
    CanvasAssetInfraDataObj selectActiveById(@Param("id") String id);

}
