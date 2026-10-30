package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

/** 设置项-标签关联 Mapper。 */
@Mapper
public  interface SettingTagInfraMapper extends InfrastructureMapper<Object> {

    @Insert("""
            insert into setting_tag (setting_id, tag_id, created_at)
            values (#{settingId}, #{tagId}, #{createdAt})
            """)
    int insert(@Param("settingId") String settingId, @Param("tagId") String tagId,
            @Param("createdAt") LocalDateTime createdAt);

    @Delete("delete from setting_tag where setting_id = #{settingId}")
    int deleteBySettingId(@Param("settingId") String settingId);

    @Select("select tag_id from setting_tag where setting_id = #{settingId} order by created_at")
    List<String> selectTagIdsBySettingId(@Param("settingId") String settingId);

    @Select("select setting_id from setting_tag where tag_id = #{tagId} order by created_at")
    List<String> selectSettingIdsByTagId(@Param("tagId") String tagId);

    @Select("select count(*) from setting_tag where tag_id = #{tagId}")
    long countByTagId(@Param("tagId") String tagId);

    @Update("update setting_tag set tag_id = #{toTagId} where tag_id = #{fromTagId}")
    int remapTagId(@Param("fromTagId") String fromTagId, @Param("toTagId") String toTagId);

}
