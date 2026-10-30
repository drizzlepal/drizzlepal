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
public  interface ScheduleTagInfraMapper extends InfrastructureMapper<Object> {

    @Insert("""
            insert into schedule_tag(schedule_id, tag_id, created_at)
            values (#{relation.scheduleId}, #{relation.tagId}, #{relation.createdAt})
            """)
    int insert(@Param("relation") ScheduleTagRelationInfraDataObj relation);

    @Delete("delete from schedule_tag where schedule_id = #{scheduleId}")
    int deleteByScheduleId(@Param("scheduleId") String scheduleId);

    @Select("select tag_id from schedule_tag where schedule_id = #{scheduleId} order by created_at")
    List<String> selectTagIdsByScheduleId(@Param("scheduleId") String scheduleId);

    @Select("""
            <script>
            select distinct schedule_id from schedule_tag where tag_id in
            <foreach collection="tagIds" item="tagId" open="(" separator="," close=")">#{tagId}</foreach>
            </script>
            """)
    List<String> selectScheduleIdsByTagIds(@Param("tagIds") List<String> tagIds);

    @Select("""
            select count(*) from schedule_tag st
            join schedule s on s.id = st.schedule_id and s.deleted = false
            where st.tag_id = #{tagId}
            """)
    long countByTagId(@Param("tagId") String tagId);

    @Update("update schedule_tag set tag_id = #{toTagId} where tag_id = #{fromTagId}")
    int remapTagId(@Param("fromTagId") String fromTagId, @Param("toTagId") String toTagId);

}
