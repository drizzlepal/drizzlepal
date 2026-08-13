package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Repository;

import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicy;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.DataPermissionPolicyAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.DataPermissionPolicyMapper;

@Repository
public class DataPermissionPolicyRepositoryImpl implements DataPermissionPolicyRepository {

    private final DataPermissionPolicyMapper mapper;

    public DataPermissionPolicyRepositoryImpl(DataPermissionPolicyMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<DataPermissionPolicy> findByRoleIdsAndResourceId(Set<RoleId> roleIds, ResourceId resourceId) {
        List<String> roleIdValues = roleIds.stream().map(RoleId::getValue).toList();
        return mapper.selectByRoleIdsAndResourceId(roleIdValues, resourceId.getValue()).stream()
                .map(DataPermissionPolicyAssembler::toDomain).toList();
    }

}
