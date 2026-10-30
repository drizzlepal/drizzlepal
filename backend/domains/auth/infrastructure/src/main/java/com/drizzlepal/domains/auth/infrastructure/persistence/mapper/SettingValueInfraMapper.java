package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SettingValueInfraDataObj;
import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

/** 设置值 Mapper。 */
@Mapper
public  interface SettingValueInfraMapper extends InfrastructureMapper<SettingValueInfraDataObj> {

    @Insert("""
            insert into setting_value (id, setting_id, scope_type, scope_id, value, deleted,
                created_by, updated_by, created_at, updated_at)
            values (#{sv.id}, #{sv.settingId}, #{sv.scopeType}, #{sv.scopeId}, #{sv.value}, #{sv.deleted},
                #{sv.createdBy}, #{sv.updatedBy}, #{sv.createdAt}, #{sv.updatedAt})
            """)
    int insert(@Param("sv") SettingValueInfraDataObj settingValue);

    @Select("""
            select id, setting_id, scope_type, scope_id, value, deleted,
                created_by, updated_by, deleted_by, created_at, updated_at, deleted_at
            from setting_value
            where setting_id = #{settingId} and scope_type = #{scopeType}
                and (scope_id = #{scopeId} or (scope_id is null and #{scopeId} is null))
                and deleted = false
            """)
    SettingValueInfraDataObj selectBySettingIdAndScope(@Param("settingId") String settingId, @Param("scopeType") String scopeType,
            @Param("scopeId") String scopeId);

    @Select("""
            select id, setting_id, scope_type, scope_id, value, deleted,
                created_by, updated_by, deleted_by, created_at, updated_at, deleted_at
            from setting_value
            where setting_id = #{settingId} and scope_type = 'SYSTEM' and deleted = false
            """)
    SettingValueInfraDataObj selectSystemValue(@Param("settingId") String settingId);

    @Select("""
            select id, setting_id, scope_type, scope_id, value, deleted,
                created_by, updated_by, deleted_by, created_at, updated_at, deleted_at
            from setting_value
            where setting_id = #{settingId} and scope_type = 'USER' and scope_id = #{userId} and deleted = false
            """)
    SettingValueInfraDataObj selectUserValue(@Param("settingId") String settingId, @Param("userId") String userId);

    @Select("""
            select id, setting_id, scope_type, scope_id, value, deleted,
                created_by, updated_by, deleted_by, created_at, updated_at, deleted_at
            from setting_value
            where scope_type = 'SYSTEM' and deleted = false
            """)
    List<SettingValueInfraDataObj> selectAllSystemValues();

    @Select("""
            select id, setting_id, scope_type, scope_id, value, deleted,
                created_by, updated_by, deleted_by, created_at, updated_at, deleted_at
            from setting_value
            where scope_type = 'USER' and scope_id = #{userId} and deleted = false
            """)
    List<SettingValueInfraDataObj> selectAllByUserId(@Param("userId") String userId);

}
