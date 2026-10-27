package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicy;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;

public interface DataPermissionPolicyRepository extends DomainRepository {

    DataPermissionPolicy save(DataPermissionPolicy policy);

    List<DataPermissionPolicy> saveAll(List<DataPermissionPolicy> policies);

    Optional<DataPermissionPolicy> findById(DataPermissionPolicyId policyId);

    List<DataPermissionPolicy> findByRoleIdsAndResourceId(Set<RoleId> roleIds, ResourceId resourceId);

    List<DataPermissionPolicy> findByScopeTypeAndValue(String scopeType, String scopeValue);

    void deleteById(DataPermissionPolicyId policyId);

    PageResult<DataPermissionPolicy> findPage(int page, int size, String roleId, String resourceId);

}
