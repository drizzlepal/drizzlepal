package com.drizzlepal.domains.agentic.infrastructure.persistence.repository;

import com.drizzlepal.domains.agentic.domain.model.aggregate.Provider;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderId;
import com.drizzlepal.domains.agentic.domain.repository.ProviderRepository;
import com.drizzlepal.domains.agentic.infrastructure.persistence.assembler.ProviderAssembler;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.ProviderDO;
import com.drizzlepal.domains.agentic.infrastructure.persistence.mapper.ProviderMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.commons.security.TokenContextProvider;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** 提供商仓储实现。 */
@Repository
public class ProviderRepositoryImpl extends BaseMybatisPlusRepository<ProviderMapper, ProviderDO> implements ProviderRepository {

    private final TokenContextProvider tokenContextProvider;

    public ProviderRepositoryImpl(ProviderMapper providerMapper, TokenContextProvider tokenContextProvider) {
        super(providerMapper);
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public Provider save(Provider provider) {
        ProviderDO providerDO = ProviderAssembler.toDO(provider);
        saveOrUpdate(providerDO);
        ProviderAssembler.toDomain(providerDO); // updates provider with audit fields
        return provider;
    }

    @Override
    public Optional<Provider> findById(ProviderId providerId) {
        return findActiveById(providerId.getValue()).map(ProviderAssembler::toDomain);
    }

    @Override
    public List<Provider> findAll() {
        return findActive().stream().map(ProviderAssembler::toDomain).toList();
    }

    @Override
    public List<Provider> findByEnabled(Boolean enabled) {
        return lambdaQuery()
                .eq(ProviderDO::getEnabled, enabled)
                .list()
                .stream()
                .map(ProviderAssembler::toDomain)
                .toList();
    }

    @Override
    public boolean existsByNameAndIdNot(String name, ProviderId id) {
        return lambdaQuery()
                .eq(ProviderDO::getName, name)
                .ne(ProviderDO::getId, id != null ? id.getValue() : null)
                .eq(ProviderDO::getDeleted, Boolean.FALSE)
                .exists();
    }

    @Override
    public void deleteById(ProviderId providerId) {
        findById(providerId).ifPresent(provider -> {
            provider.markDeleted(tokenContextProvider.getUserId().orElse(null));
            updateById(ProviderAssembler.toDO(provider));
        });
    }
}