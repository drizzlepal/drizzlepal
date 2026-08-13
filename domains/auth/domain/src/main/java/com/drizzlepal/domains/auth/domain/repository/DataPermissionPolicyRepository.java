package com.drizzlepal.domains.auth.domain.repository;

import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicy;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;

public interface DataPermissionPolicyRepository {

    List<DataPermissionPolicy> findByRoleIdsAndResourceId(Set<RoleId> roleIds, ResourceId resourceId);

}
