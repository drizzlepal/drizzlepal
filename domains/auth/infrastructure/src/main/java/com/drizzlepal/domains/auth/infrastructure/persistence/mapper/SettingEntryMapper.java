package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SettingEntryDO;

@Mapper
public interface SettingEntryMapper extends InfrastructureMapper<SettingEntryDO> {

    @Select("""
            <script>
            select id, setting_key as settingKey, scope_type as scopeType, scope_id as scopeId, value,
                   deleted, created_by as createdBy, updated_by as updatedBy, deleted_by as deletedBy,
                   created_at as createdAt, updated_at as updatedAt, deleted_at as deletedAt
            from setting_entries
            where deleted = false
              and setting_key = #{settingKey}
              and scope_type = #{scopeType}
            <choose>
                <when test='scopeId == null'>
                  and scope_id is null
                </when>
                <otherwise>
                  and scope_id = #{scopeId}
                </otherwise>
            </choose>
            limit 1
            </script>
            """)
    SettingEntryDO selectActiveByScope(String settingKey, String scopeType, String scopeId);

    @Select("""
            <script>
            select id, setting_key as settingKey, scope_type as scopeType, scope_id as scopeId, value,
                   deleted, created_by as createdBy, updated_by as updatedBy, deleted_by as deletedBy,
                   created_at as createdAt, updated_at as updatedAt, deleted_at as deletedAt
            from setting_entries
            where deleted = false
              and scope_type = #{scopeType}
            <choose>
                <when test='scopeId == null'>
                  and scope_id is null
                </when>
                <otherwise>
                  and scope_id = #{scopeId}
                </otherwise>
            </choose>
            order by setting_key asc
            </script>
            """)
    List<SettingEntryDO> selectAllActiveByScope(String scopeType, String scopeId);

}
