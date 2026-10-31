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

    DataPermissionPolicyDomainAggregate save(DataPermissionPolicyDomainAggregate policy);

    List<DataPermissionPolicyDomainAggregate> saveAll(List<DataPermissionPolicyDomainAggregate> policies);

    Optional<DataPermissionPolicyDomainAggregate> findById(DataPermissionPolicyIdDomainValueObj policyId);

    List<DataPermissionPolicyDomainAggregate> findByRoleIdsAndResourceId(Set<RoleIdDomainValueObj> roleIds,
            ResourceIdDomainValueObj resourceId);

    List<DataPermissionPolicyDomainAggregate> findByScopeTypeAndValue(String scopeType, String scopeValue);

    void deleteById(DataPermissionPolicyIdDomainValueObj policyId);

    PageResult<DataPermissionPolicyDomainAggregate> findPage(int page, int size, String roleId, String resourceId);

}
