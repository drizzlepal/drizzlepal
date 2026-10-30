package com.drizzlepal.domains.agentic.infrastructure.persistence.repository;

import com.drizzlepal.domains.agentic.domain.model.aggregate.ProviderDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.repository.ProviderRepositoryDomainRepository;
import com.drizzlepal.domains.agentic.infrastructure.assembler.ProviderAssembler;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.ProviderDO;
import com.drizzlepal.domains.agentic.infrastructure.persistence.mapper.ProviderMapper;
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
public class ProviderRepositoryImpl extends BaseMybatisPlusRepository<ProviderMapper, ProviderDO>
        implements ProviderRepositoryDomainRepository {

    private final TokenContextProvider tokenContextProvider;

    public ProviderRepositoryImpl(ProviderMapper providerMapper, TokenContextProvider tokenContextProvider) {
        super(providerMapper);
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public ProviderDomainAggregate save(ProviderDomainAggregate provider) {
        ProviderDO providerDO = ProviderAssembler.toDO(provider);
        saveOrUpdate(providerDO);
        provider.setCreatedAt(providerDO.getCreatedAt());
        provider.setUpdatedAt(providerDO.getUpdatedAt());
        provider.setCreatedBy(providerDO.getCreatedBy());
        provider.setUpdatedBy(providerDO.getUpdatedBy());
        return provider;
    }

    @Override
    public Optional<ProviderDomainAggregate> findById(ProviderIdDomainValueObj providerId) {
        return findActiveById(providerId.getValue().toString()).map(ProviderAssembler::toDomain);
    }

    @Override
    public List<ProviderDomainAggregate> findAll() {
        QueryWrapper<ProviderDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        return mapper.selectList(wrapper).stream().map(ProviderAssembler::toDomain).toList();
    }

    @Override
    public List<ProviderDomainAggregate> findByEnabled(Boolean enabled) {
        LambdaQueryWrapper<ProviderDO> wrapper = new LambdaQueryWrapper<ProviderDO>()
                .eq(ProviderDO::getEnabled, enabled).eq(ProviderDO::getDeleted, Boolean.FALSE);
        return mapper.selectList(wrapper).stream().map(ProviderAssembler::toDomain).toList();
    }

    @Override
    public boolean existsByNameAndIdNot(String name, ProviderIdDomainValueObj id) {
        LambdaQueryWrapper<ProviderDO> wrapper = new LambdaQueryWrapper<ProviderDO>().eq(ProviderDO::getName, name)
                .eq(ProviderDO::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(ProviderDO::getId, id.getValue().toString());
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(ProviderIdDomainValueObj providerId) {
        findById(providerId).ifPresent(provider -> {
            provider.markDeleted(tokenContextProvider.getUserId().orElse(null));
            ProviderDO providerDO = new ProviderDO();
            providerDO.setId(provider.getId().getValue().toString());
            providerDO.setDeletedBy(provider.getDeletedBy());
            providerDO.setDeletedAt(provider.getDeletedAt());
            softDeleteById(providerDO);
        });
    }

    @Override
    protected void beforeCreate(ProviderDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(ProviderDO existed, ProviderDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }
}