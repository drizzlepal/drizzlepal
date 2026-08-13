package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.DataPermissionPolicyDO;

@Mapper
public interface DataPermissionPolicyMapper extends BaseMapper<DataPermissionPolicyDO> {

    @Select("""
            <script>
            select id, role_id as roleId, resource_id as resourceId, scope_type as scopeType,
                   scope_values as scopeValues,
                   deleted, created_by as createdBy, updated_by as updatedBy, deleted_by as deletedBy,
                   created_at as createdAt, updated_at as updatedAt, deleted_at as deletedAt
            from data_permission_policies
            where deleted = false
              and resource_id = #{resourceId}
              and role_id in
              <foreach item='roleId' collection='roleIds' open='(' separator=',' close=')'>
                  #{roleId}
              </foreach>
            </script>
            """)
    List<DataPermissionPolicyDO> selectByRoleIdsAndResourceId(List<String> roleIds, String resourceId);

}
