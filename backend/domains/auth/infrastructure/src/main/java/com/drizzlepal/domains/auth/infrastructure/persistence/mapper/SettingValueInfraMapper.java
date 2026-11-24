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
public interface SettingValueInfraMapper extends InfrastructureMapper<SettingValueInfraDataObj> {

    /** 插入记录。 */
    @Insert("""
            insert into auth.setting_value (id, setting_id, scope_type, scope_id, value, deleted,
                created_by, updated_by, created_at, updated_at)
            values (#{sv.id}, #{sv.settingId}, #{sv.scopeType}, #{sv.scopeId}, #{sv.value}, #{sv.deleted},
                #{sv.createdBy}, #{sv.updatedBy}, #{sv.createdAt}, #{sv.updatedAt})
            """)
    int insert(@Param("sv") SettingValueInfraDataObj settingValue);

    /** 按设置ID与范围查询。 */
    @Select("""
            select id, setting_id, scope_type, scope_id, value, deleted,
                created_by, updated_by, deleted_by, created_at, updated_at, deleted_at
            from auth.setting_value
            where setting_id = #{settingId} and scope_type = #{scopeType}
                and (scope_id = #{scopeId} or (scope_id is null and #{scopeId} is null))
                and deleted = false
            """)
    SettingValueInfraDataObj selectBySettingIdAndScope(@Param("settingId") String settingId,
            @Param("scopeType") String scopeType, @Param("scopeId") String scopeId);

    /** 查询系统值。 */
    @Select("""
            select id, setting_id, scope_type, scope_id, value, deleted,
                created_by, updated_by, deleted_by, created_at, updated_at, deleted_at
            from auth.setting_value
            where setting_id = #{settingId} and scope_type = 'SYSTEM' and deleted = false
            """)
    SettingValueInfraDataObj selectSystemValue(@Param("settingId") String settingId);

    /** 查询用户值。 */
    @Select("""
            select id, setting_id, scope_type, scope_id, value, deleted,
                created_by, updated_by, deleted_by, created_at, updated_at, deleted_at
            from auth.setting_value
            where setting_id = #{settingId} and scope_type = 'USER' and scope_id = #{userId} and deleted = false
            """)
    SettingValueInfraDataObj selectUserValue(@Param("settingId") String settingId, @Param("userId") String userId);

    /** 查询全部系统值。 */
    @Select("""
            select id, setting_id, scope_type, scope_id, value, deleted,
                created_by, updated_by, deleted_by, created_at, updated_at, deleted_at
            from auth.setting_value
            where scope_type = 'SYSTEM' and deleted = false
            """)
    List<SettingValueInfraDataObj> selectAllSystemValues();

    /** 按用户ID查询全部。 */
    @Select("""
            select id, setting_id, scope_type, scope_id, value, deleted,
                created_by, updated_by, deleted_by, created_at, updated_at, deleted_at
            from auth.setting_value
            where scope_type = 'USER' and scope_id = #{userId} and deleted = false
            """)
    List<SettingValueInfraDataObj> selectAllByUserId(@Param("userId") String userId);

}
