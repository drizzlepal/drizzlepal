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
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicy;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.DataPermissionPolicyAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.DataPermissionPolicyDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.DataPermissionPolicyScopeValueDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.DataPermissionPolicyMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.DataPermissionPolicyScopeValueMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class DataPermissionPolicyRepositoryImpl
        extends BaseMybatisPlusRepository<DataPermissionPolicyMapper, DataPermissionPolicyDO>
        implements DataPermissionPolicyRepository {

    private final TokenContextProvider tokenContextProvider;

    private final DataPermissionPolicyScopeValueMapper scopeValueMapper;

    /**
     * 构造数据权限策略仓储实现。
     *
     * @param mapper               数据权限策略 Mapper
     * @param tokenContextProvider 令牌上下文提供者
     * @param scopeValueMapper     数据权限策略范围值 Mapper
     */
    public DataPermissionPolicyRepositoryImpl(DataPermissionPolicyMapper mapper,
            TokenContextProvider tokenContextProvider, DataPermissionPolicyScopeValueMapper scopeValueMapper) {
        super(mapper);
        this.tokenContextProvider = tokenContextProvider;
        this.scopeValueMapper = scopeValueMapper;
    }

    @Override
    @Transactional
    public DataPermissionPolicy save(DataPermissionPolicy policy) {
        DataPermissionPolicyDO dataObject = DataPermissionPolicyAssembler.toDO(policy);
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
    public List<DataPermissionPolicy> saveAll(List<DataPermissionPolicy> policies) {
        List<DataPermissionPolicy> saved = new java.util.ArrayList<>(policies.size());
        for (DataPermissionPolicy policy : policies) {
            saved.add(save(policy));
        }
        return saved;
    }

    @Override
    public Optional<DataPermissionPolicy> findById(DataPermissionPolicyId policyId) {
        return findActiveById(policyId.getValue()).map(dataObject -> {
            DataPermissionPolicy policy = DataPermissionPolicyAssembler.toDomain(dataObject);
            List<DataPermissionPolicyScopeValueDO> values = scopeValueMapper.selectByPolicyId(policyId.getValue());
            policy.setScopeValues(values.stream().map(DataPermissionPolicyScopeValueDO::getValue).toList());
            return policy;
        });
    }

    @Override
    public List<DataPermissionPolicy> findByRoleIdsAndResourceId(Set<RoleId> roleIds, ResourceId resourceId) {
        List<String> roleIdValues = roleIds.stream().map(RoleId::getValue).toList();
        List<DataPermissionPolicyDO> policyObjects = mapper.selectByRoleIdsAndResourceId(roleIdValues,
                resourceId.getValue());
        if (policyObjects.isEmpty()) {
            return List.of();
        }
        List<String> policyIds = policyObjects.stream().map(DataPermissionPolicyDO::getId).toList();
        List<DataPermissionPolicyScopeValueDO> valueObjects = scopeValueMapper.selectByPolicyIds(policyIds);
        return policyObjects.stream().map(dataObject -> {
            DataPermissionPolicy policy = DataPermissionPolicyAssembler.toDomain(dataObject);
            policy.setScopeValues(valueObjects.stream().filter(value -> value.getPolicyId().equals(dataObject.getId()))
                    .map(DataPermissionPolicyScopeValueDO::getValue).toList());
            return policy;
        }).toList();
    }

    @Override
    public List<DataPermissionPolicy> findByScopeTypeAndValue(String scopeType, String scopeValue) {
        List<DataPermissionPolicyDO> policyObjects = mapper.selectByScopeTypeAndValue(scopeType, scopeValue);
        if (policyObjects.isEmpty()) {
            return List.of();
        }
        List<String> policyIds = policyObjects.stream().map(DataPermissionPolicyDO::getId).toList();
        List<DataPermissionPolicyScopeValueDO> valueObjects = scopeValueMapper.selectByPolicyIds(policyIds);
        return policyObjects.stream().map(dataObject -> {
            DataPermissionPolicy policy = DataPermissionPolicyAssembler.toDomain(dataObject);
            policy.setScopeValues(valueObjects.stream().filter(value -> value.getPolicyId().equals(dataObject.getId()))
                    .map(DataPermissionPolicyScopeValueDO::getValue).toList());
            return policy;
        }).toList();
    }

    @Override
    @Transactional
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

    private void replaceScopeValues(DataPermissionPolicy policy) {
        QueryWrapper<DataPermissionPolicyScopeValueDO> wrapper = new QueryWrapper<>();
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
            DataPermissionPolicyScopeValueDO valueDO = new DataPermissionPolicyScopeValueDO();
            valueDO.setId(java.util.UUID.randomUUID().toString().replace("-", ""));
            valueDO.setPolicyId(policy.getId().getValue());
            valueDO.setScopeType(policy.getScopeType().name());
            valueDO.setValue(scopeValue);
            scopeValueMapper.insert(valueDO);
        }
    }

    @Override
    public PageResult<DataPermissionPolicy> findPage(int page, int size, String roleId, String resourceId) {
        Page<DataPermissionPolicyDO> mpPage = new Page<>(page, size);
        QueryWrapper<DataPermissionPolicyDO> wrapper = new QueryWrapper<DataPermissionPolicyDO>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (roleId != null && !roleId.isBlank()) {
            wrapper.eq("role_id", roleId);
        }
        if (resourceId != null && !resourceId.isBlank()) {
            wrapper.eq("resource_id", resourceId);
        }
        wrapper.orderByAsc("created_at");
        mpPage = mapper.selectPage(mpPage, wrapper);
        List<DataPermissionPolicy> records = mpPage.getRecords().stream().map(DataPermissionPolicyAssembler::toDomain)
                .toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
