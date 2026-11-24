package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.DataPermissionPolicyInfraDataObj;

@Mapper
public interface DataPermissionPolicyInfraMapper extends InfrastructureMapper<DataPermissionPolicyInfraDataObj> {

    /** 按角色ID列表与资源ID查询。 */
    @Select("""
            <script>
            select id, role_id as roleId, resource_id as resourceId, scope_type as scopeType,
                   deleted, created_by as createdBy, updated_by as updatedBy, deleted_by as deletedBy,
                   created_at as createdAt, updated_at as updatedAt, deleted_at as deletedAt
            from auth.data_permission_policies
            where deleted = false
              and resource_id = #{resourceId}
              and role_id in
              <foreach item='roleId' collection='roleIds' open='(' separator=',' close=')'>
                  #{roleId}
              </foreach>
            </script>
            """)
    List<DataPermissionPolicyInfraDataObj> selectByRoleIdsAndResourceId(List<String> roleIds, String resourceId);

    /** 按标签ID在范围值内统计数量。 */
    @Select("""
            select count(*) from auth.data_permission_policy_scope_values sv
            join auth.data_permission_policies p on p.id = sv.policy_id
            where p.deleted = false and sv.value = #{tagId}
            """)
    long countByTagIdInScopeValues(@Param("tagId") String tagId);

    /** 按标签ID在范围值内查询。 */
    @Select("""
            select p.id, p.role_id as roleId, p.resource_id as resourceId, p.scope_type as scopeType,
                   p.deleted, p.created_by as createdBy, p.updated_by as updatedBy, p.deleted_by as deletedBy,
                   p.created_at as createdAt, p.updated_at as updatedAt, p.deleted_at as deletedAt
            from auth.data_permission_policy_scope_values sv
            join auth.data_permission_policies p on p.id = sv.policy_id
            where p.deleted = false and sv.value = #{tagId}
            """)
    List<DataPermissionPolicyInfraDataObj> selectByTagIdInScopeValues(@Param("tagId") String tagId);

    /** 更新范围值。 */
    @Update("""
            update auth.data_permission_policy_scope_values
            set value = #{toTagId}
            where value = #{fromTagId}
            and (scope_type = 'TAG_ID_WHITELIST' or scope_type = 'TAG_ID_BLACKLIST')
            """)
    int updateScopeValue(@Param("fromTagId") String fromTagId, @Param("toTagId") String toTagId);

    /** 按范围类型与值查询。 */
    @Select("""
            select p.id, p.role_id as roleId, p.resource_id as resourceId, p.scope_type as scopeType,
                   p.deleted, p.created_by as createdBy, p.updated_by as updatedBy, p.deleted_by as deletedBy,
                   p.created_at as createdAt, p.updated_at as updatedAt, p.deleted_at as deletedAt
            from auth.data_permission_policy_scope_values sv
            join auth.data_permission_policies p on p.id = sv.policy_id
            where p.deleted = false and sv.scope_type = #{scopeType} and sv.value = #{scopeValue}
            """)
    List<DataPermissionPolicyInfraDataObj> selectByScopeTypeAndValue(@Param("scopeType") String scopeType,
            @Param("scopeValue") String scopeValue);

}
