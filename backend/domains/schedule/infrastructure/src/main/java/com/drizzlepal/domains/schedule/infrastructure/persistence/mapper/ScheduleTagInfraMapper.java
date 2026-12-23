package com.drizzlepal.domains.schedule.infrastructure.persistence.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;
import com.drizzlepal.domains.schedule.infrastructure.persistence.dataobject.ScheduleTagRelationInfraDataObj;

@Mapper
public interface ScheduleTagInfraMapper extends InfrastructureMapper<Object> {

    /** 插入记录。 */
    @Insert("""
            insert into schedule.schedule_tag(schedule_id, tag_id, created_at)
            values (#{relation.scheduleId}, #{relation.tagId}, #{relation.createdAt})
            """)
    int insert(@Param("relation") ScheduleTagRelationInfraDataObj relation);
    /** 按排班ID删除。 */

    @Delete("delete from schedule.schedule_tag where schedule_id = #{scheduleId}")
    int deleteByScheduleId(@Param("scheduleId") String scheduleId);
    /** 按排班ID查询标签ID列表。 */

    @Select("select tag_id from schedule.schedule_tag where schedule_id = #{scheduleId} order by created_at")
    List<String> selectTagIdsByScheduleId(@Param("scheduleId") String scheduleId);

    /** 按标签ID列表查询排班ID列表。 */
    @Select("""
            <script>
            select distinct schedule_id from schedule.schedule_tag where tag_id in
            <foreach collection="tagIds" item="tagId" open="(" separator="," close=")">#{tagId}</foreach>
            </script>
            """)
    List<String> selectScheduleIdsByTagIds(@Param("tagIds") List<String> tagIds);

    /** 按标签ID统计数量。 */
    @Select("""
            select count(*) from schedule.schedule_tag st
            join schedule.schedule s on s.id = st.schedule_id and s.deleted = false
            where st.tag_id = #{tagId}
            """)
    long countByTagId(@Param("tagId") String tagId);
    /** 重映射标签ID。 */

    @Update("update schedule.schedule_tag set tag_id = #{toTagId} where tag_id = #{fromTagId}")
    int remapTagId(@Param("fromTagId") String fromTagId, @Param("toTagId") String toTagId);

}
