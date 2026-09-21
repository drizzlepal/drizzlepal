package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Repository;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicy;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.DataPermissionPolicyAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.DataPermissionPolicyDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.DataPermissionPolicyMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class DataPermissionPolicyRepositoryImpl
        extends
            BaseMybatisPlusRepository<DataPermissionPolicyMapper, DataPermissionPolicyDO>
        implements
            DataPermissionPolicyRepository {

    private final TokenContextProvider tokenContextProvider;

    public DataPermissionPolicyRepositoryImpl(DataPermissionPolicyMapper mapper,
            TokenContextProvider tokenContextProvider) {
        super(mapper);
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public DataPermissionPolicy save(DataPermissionPolicy policy) {
        DataPermissionPolicyDO dataObject = DataPermissionPolicyAssembler.toDO(policy);
        saveOrUpdate(dataObject);
        policy.setCreatedAt(dataObject.getCreatedAt());
        policy.setUpdatedAt(dataObject.getUpdatedAt());
        policy.setCreatedBy(dataObject.getCreatedBy());
        policy.setUpdatedBy(dataObject.getUpdatedBy());
        return policy;
    }

    @Override
    public Optional<DataPermissionPolicy> findById(DataPermissionPolicyId policyId) {
        return findActiveById(policyId.getValue()).map(DataPermissionPolicyAssembler::toDomain);
    }

    @Override
    public List<DataPermissionPolicy> findByRoleIdsAndResourceId(Set<RoleId> roleIds, ResourceId resourceId) {
        List<String> roleIdValues = roleIds.stream().map(RoleId::getValue).toList();
        return mapper.selectByRoleIdsAndResourceId(roleIdValues, resourceId.getValue()).stream()
                .map(DataPermissionPolicyAssembler::toDomain).toList();
    }

    @Override
    public void deleteById(DataPermissionPolicyId policyId) {
        findById(policyId).ifPresent(policy -> {
            policy.markDeleted(tokenContextProvider.getUserId().orElse(null));
            DataPermissionPolicyDO dataObject = new DataPermissionPolicyDO();
            dataObject.setId(policy.getId().getValue());
            dataObject.setDeletedBy(policy.getDeletedBy());
            dataObject.setDeletedAt(policy.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(DataPermissionPolicyDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(DataPermissionPolicyDO existed, DataPermissionPolicyDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
