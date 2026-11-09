package com.drizzlepal.domains.agentic.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import com.drizzlepal.domains.agentic.domain.model.aggregate.ProviderDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.repository.ProviderRepositoryDomainRepository;
import com.drizzlepal.domains.agentic.infrastructure.assembler.ProviderInfraAssembler;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.ProviderInfraDataObj;
import com.drizzlepal.domains.agentic.infrastructure.persistence.mapper.ProviderInfraMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** 提供商仓储实现。 */
@Repository
public class ProviderInfraRepository extends BaseMybatisPlusRepository<ProviderInfraMapper, ProviderInfraDataObj>
        implements ProviderRepositoryDomainRepository, InfrastructureRepository {

    /** 令牌上下文提供器，用于获取当前操作人 ID。 */
    private final TokenContextProvider tokenContextProvider;

    /** 构造提供商仓储实现。 */
    public ProviderInfraRepository(ProviderInfraMapper providerMapper, TokenContextProvider tokenContextProvider) {
        super(providerMapper);
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public ProviderDomainAggregate save(ProviderDomainAggregate provider) {
        ProviderInfraDataObj providerDO = ProviderInfraAssembler.toDO(provider);
        saveOrUpdate(providerDO);
        provider.setCreatedAt(providerDO.getCreatedAt());
        provider.setUpdatedAt(providerDO.getUpdatedAt());
        provider.setCreatedBy(providerDO.getCreatedBy());
        provider.setUpdatedBy(providerDO.getUpdatedBy());
        return provider;
    }

    @Override
    public Optional<ProviderDomainAggregate> findById(ProviderIdDomainValueObj providerId) {
        return findActiveById(providerId.getValue().toString()).map(ProviderInfraAssembler::toDomain);
    }

    @Override
    public List<ProviderDomainAggregate> findAll() {
        QueryWrapper<ProviderInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        return mapper.selectList(wrapper).stream().map(ProviderInfraAssembler::toDomain).toList();
    }

    @Override
    public List<ProviderDomainAggregate> findByEnabled(Boolean enabled) {
        LambdaQueryWrapper<ProviderInfraDataObj> wrapper = new LambdaQueryWrapper<ProviderInfraDataObj>()
                .eq(ProviderInfraDataObj::getEnabled, enabled).eq(ProviderInfraDataObj::getDeleted, Boolean.FALSE);
        return mapper.selectList(wrapper).stream().map(ProviderInfraAssembler::toDomain).toList();
    }

    @Override
    public boolean existsByNameAndIdNot(String name, ProviderIdDomainValueObj id) {
        LambdaQueryWrapper<ProviderInfraDataObj> wrapper = new LambdaQueryWrapper<ProviderInfraDataObj>()
                .eq(ProviderInfraDataObj::getName, name).eq(ProviderInfraDataObj::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(ProviderInfraDataObj::getId, id.getValue().toString());
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(ProviderIdDomainValueObj providerId) {
        findById(providerId).ifPresent(provider -> {
            provider.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            ProviderInfraDataObj providerDO = new ProviderInfraDataObj();
            providerDO.setId(provider.getId().getValue().toString());
            providerDO.setDeletedBy(provider.getDeletedBy());
            providerDO.setDeletedAt(provider.getDeletedAt());
            softDeleteById(providerDO);
        });
    }

    @Override
    protected void beforeCreate(ProviderInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(ProviderInfraDataObj existed, ProviderInfraDataObj current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }
}