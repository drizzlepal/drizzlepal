package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicyDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;

public interface DataPermissionPolicyRepositoryDomainRepository extends DomainRepository {

    /** 保存数据权限策略。 */
    DataPermissionPolicyDomainAggregate save(DataPermissionPolicyDomainAggregate policy);

    /** 批量保存数据权限策略。 */
    List<DataPermissionPolicyDomainAggregate> saveAll(List<DataPermissionPolicyDomainAggregate> policies);

    /** 按 ID 查找数据权限策略。 */
    Optional<DataPermissionPolicyDomainAggregate> findById(DataPermissionPolicyIdDomainValueObj policyId);

    /** 按角色和资源 ID 查找数据权限策略列表。 */
    List<DataPermissionPolicyDomainAggregate> findByRoleIdsAndResourceId(Set<RoleIdDomainValueObj> roleIds,
            ResourceIdDomainValueObj resourceId);

    /** 按范围类型和范围值查找数据权限策略列表。 */
    List<DataPermissionPolicyDomainAggregate> findByScopeTypeAndValue(String scopeType, String scopeValue);

    /** 按 ID 删除数据权限策略。 */
    void deleteById(DataPermissionPolicyIdDomainValueObj policyId);

    /** 分页查找数据权限策略。 */
    PageResult<DataPermissionPolicyDomainAggregate> findPage(int page, int size, String roleId, String resourceId);

}
