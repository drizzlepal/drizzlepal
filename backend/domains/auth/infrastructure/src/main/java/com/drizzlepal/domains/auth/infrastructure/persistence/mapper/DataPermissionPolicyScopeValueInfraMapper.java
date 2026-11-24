package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.DataPermissionPolicyScopeValueInfraDataObj;
import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

@Mapper
public interface DataPermissionPolicyScopeValueInfraMapper
        extends
            InfrastructureMapper<DataPermissionPolicyScopeValueInfraDataObj> {

    /** 按策略ID查询。 */
    @Select("""
            select id, policy_id as policyId, scope_type as scopeType, value
            from auth.data_permission_policy_scope_values
            where policy_id = #{policyId}
            order by scope_type, value
            """)
    List<DataPermissionPolicyScopeValueInfraDataObj> selectByPolicyId(@Param("policyId") String policyId);

    /** 按策略ID列表查询。 */
    @Select("""
            <script>
            select id, policy_id as policyId, scope_type as scopeType, value
            from auth.data_permission_policy_scope_values
            where policy_id in
            <foreach item='policyId' collection='policyIds' open='(' separator=',' close=')'>
                #{policyId}
            </foreach>
            </script>
            """)
    List<DataPermissionPolicyScopeValueInfraDataObj> selectByPolicyIds(@Param("policyIds") List<String> policyIds);

}
