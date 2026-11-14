package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicyDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.assembler.DataPermissionPolicyInfraAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.DataPermissionPolicyInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.DataPermissionPolicyScopeValueInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.DataPermissionPolicyInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.DataPermissionPolicyScopeValueInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class DataPermissionPolicyInfraRepository
        extends BaseMybatisPlusRepository<DataPermissionPolicyInfraMapper, DataPermissionPolicyInfraDataObj>
        implements DataPermissionPolicyRepositoryDomainRepository {

    /** 令牌上下文提供者（用于审计操作人）。 */
    private final TokenContextProvider tokenContextProvider;

    /** 数据权限策略范围值 Mapper。 */
    private final DataPermissionPolicyScopeValueInfraMapper scopeValueMapper;

    /**
     * 构造数据权限策略仓储实现。
     *
     * @param mapper               数据权限策略 Mapper
     * @param tokenContextProvider 令牌上下文提供者
     * @param scopeValueMapper     数据权限策略范围值 Mapper
     */
    public DataPermissionPolicyInfraRepository(DataPermissionPolicyInfraMapper mapper,
            TokenContextProvider tokenContextProvider, DataPermissionPolicyScopeValueInfraMapper scopeValueMapper) {
        super(mapper);
        this.tokenContextProvider = tokenContextProvider;
        this.scopeValueMapper = scopeValueMapper;
    }

    @Override
    @Transactional
    public DataPermissionPolicyDomainAggregate save(DataPermissionPolicyDomainAggregate policy) {
        DataPermissionPolicyInfraDataObj dataObject = DataPermissionPolicyInfraAssembler.toDO(policy);
        saveOrUpdate(dataObject);
        policy.setCreatedAt(dataObject.getCreatedAt());
        policy.setUpdatedAt(dataObject.getUpdatedAt());
        policy.setCreatedBy(dataObject.getCreatedBy());
        policy.setUpdatedBy(dataObject.getUpdatedBy());
        replaceScopeValues(policy);
        return policy;
    }

    @Override
    @Transactional
    public List<DataPermissionPolicyDomainAggregate> saveAll(List<DataPermissionPolicyDomainAggregate> policies) {
        List<DataPermissionPolicyDomainAggregate> saved = new java.util.ArrayList<>(policies.size());
        for (DataPermissionPolicyDomainAggregate policy : policies) {
            saved.add(save(policy));
        }
        return saved;
    }

    @Override
    public Optional<DataPermissionPolicyDomainAggregate> findById(DataPermissionPolicyIdDomainValueObj policyId) {
        return findActiveById(policyId.getValue()).map(dataObject -> {
            DataPermissionPolicyDomainAggregate policy = DataPermissionPolicyInfraAssembler.toDomain(dataObject);
            List<DataPermissionPolicyScopeValueInfraDataObj> values = scopeValueMapper
                    .selectByPolicyId(policyId.getValue());
            policy.updateScope(policy.getScopeType(),
                    values.stream().map(DataPermissionPolicyScopeValueInfraDataObj::getValue).toList());
            return policy;
        });
    }

    @Override
    public List<DataPermissionPolicyDomainAggregate> findByRoleIdsAndResourceId(Set<RoleIdDomainValueObj> roleIds,
            ResourceIdDomainValueObj resourceId) {
        List<String> roleIdValues = roleIds.stream().map(RoleIdDomainValueObj::getValue).toList();
        List<DataPermissionPolicyInfraDataObj> policyObjects = mapper.selectByRoleIdsAndResourceId(roleIdValues,
                resourceId.getValue());
        if (policyObjects.isEmpty()) {
            return List.of();
        }
        List<String> policyIds = policyObjects.stream().map(DataPermissionPolicyInfraDataObj::getId).toList();
        List<DataPermissionPolicyScopeValueInfraDataObj> valueObjects = scopeValueMapper.selectByPolicyIds(policyIds);
        return policyObjects.stream().map(dataObject -> {
            DataPermissionPolicyDomainAggregate policy = DataPermissionPolicyInfraAssembler.toDomain(dataObject);
            policy.updateScope(policy.getScopeType(),
                    valueObjects.stream().filter(value -> value.getPolicyId().equals(dataObject.getId()))
                            .map(DataPermissionPolicyScopeValueInfraDataObj::getValue).toList());
            return policy;
        }).toList();
    }

    @Override
    public List<DataPermissionPolicyDomainAggregate> findByScopeTypeAndValue(String scopeType, String scopeValue) {
        List<DataPermissionPolicyInfraDataObj> policyObjects = mapper.selectByScopeTypeAndValue(scopeType, scopeValue);
        if (policyObjects.isEmpty()) {
            return List.of();
        }
        List<String> policyIds = policyObjects.stream().map(DataPermissionPolicyInfraDataObj::getId).toList();
        List<DataPermissionPolicyScopeValueInfraDataObj> valueObjects = scopeValueMapper.selectByPolicyIds(policyIds);
        return policyObjects.stream().map(dataObject -> {
            DataPermissionPolicyDomainAggregate policy = DataPermissionPolicyInfraAssembler.toDomain(dataObject);
            policy.updateScope(policy.getScopeType(),
                    valueObjects.stream().filter(value -> value.getPolicyId().equals(dataObject.getId()))
                            .map(DataPermissionPolicyScopeValueInfraDataObj::getValue).toList());
            return policy;
        }).toList();
    }

    @Override
    @Transactional
    public void deleteById(DataPermissionPolicyIdDomainValueObj policyId) {
        findById(policyId).ifPresent(policy -> {
            policy.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            DataPermissionPolicyInfraDataObj dataObject = new DataPermissionPolicyInfraDataObj();
            dataObject.setId(policy.getId().getValue());
            dataObject.setDeletedBy(policy.getDeletedBy());
            dataObject.setDeletedAt(policy.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(DataPermissionPolicyInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(DataPermissionPolicyInfraDataObj existed, DataPermissionPolicyInfraDataObj current,
            LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

    private void replaceScopeValues(DataPermissionPolicyDomainAggregate policy) {
        QueryWrapper<DataPermissionPolicyScopeValueInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("policy_id", policy.getId().getValue());
        scopeValueMapper.delete(wrapper);
        List<String> scopeValues = policy.getScopeValues();
        if (scopeValues == null || scopeValues.isEmpty()) {
            return;
        }
        for (String scopeValue : scopeValues) {
            if (scopeValue == null || scopeValue.isBlank()) {
                continue;
            }
            DataPermissionPolicyScopeValueInfraDataObj valueDO = new DataPermissionPolicyScopeValueInfraDataObj();
            valueDO.setId(java.util.UUID.randomUUID().toString().replace("-", ""));
            valueDO.setPolicyId(policy.getId().getValue());
            valueDO.setScopeType(policy.getScopeType().name());
            valueDO.setValue(scopeValue);
            scopeValueMapper.insert(valueDO);
        }
    }

    @Override
    public PageResult<DataPermissionPolicyDomainAggregate> findPage(int page, int size, String roleId,
            String resourceId) {
        Page<DataPermissionPolicyInfraDataObj> mpPage = new Page<>(page, size);
        QueryWrapper<DataPermissionPolicyInfraDataObj> wrapper = new QueryWrapper<DataPermissionPolicyInfraDataObj>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (roleId != null && !roleId.isBlank()) {
            wrapper.eq("role_id", roleId);
        }
        if (resourceId != null && !resourceId.isBlank()) {
            wrapper.eq("resource_id", resourceId);
        }
        wrapper.orderByAsc("created_at");
        mpPage = mapper.selectPage(mpPage, wrapper);
        List<DataPermissionPolicyDomainAggregate> records = mpPage.getRecords().stream()
                .map(DataPermissionPolicyInfraAssembler::toDomain).toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
