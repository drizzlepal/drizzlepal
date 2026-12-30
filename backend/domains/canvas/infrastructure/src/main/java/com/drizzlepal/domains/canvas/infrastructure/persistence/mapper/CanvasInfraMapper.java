package com.drizzlepal.domains.canvas.infrastructure.persistence.mapper;

import java.time.LocalDateTime;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import com.drizzlepal.domains.canvas.infrastructure.persistence.dataobject.CanvasInfraDataObj;
import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

/** 共享画布 Mapper。 */
public interface CanvasInfraMapper extends InfrastructureMapper<CanvasInfraDataObj> {

    /**
     * 查询未删除画布。
     *
     * @param id 画布 ID
     * @return 画布数据对象
     */
    @Select("select * from canvas.canvas where id = #{id} and deleted = false")
    CanvasInfraDataObj selectActiveById(@Param("id") String id);

    /**
     * 按期望版本条件更新画布内容。
     *
     * @return 受影响行数
     */
    @Update("update canvas.canvas set scene_json = #{sceneJson}, version = #{version}, "
            + "updated_by = #{updatedBy}, updated_at = #{updatedAt} "
            + "where id = #{id} and deleted = false and version = #{expectedVersion}")
    int updateWithVersion(@Param("id") String id, @Param("sceneJson") String sceneJson,
            @Param("version") long version, @Param("updatedBy") String updatedBy,
            @Param("updatedAt") LocalDateTime updatedAt, @Param("expectedVersion") long expectedVersion);

}
