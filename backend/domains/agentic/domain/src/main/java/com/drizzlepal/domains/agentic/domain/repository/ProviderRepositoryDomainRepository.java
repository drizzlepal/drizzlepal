package com.drizzlepal.domains.agentic.domain.repository;

import com.drizzlepal.domains.agentic.domain.model.aggregate.ProviderDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

public interface ProviderRepositoryDomainRepository extends DomainRepository {

    ProviderDomainAggregate save(ProviderDomainAggregate provider);

    java.util.Optional<ProviderDomainAggregate> findById(ProviderIdDomainValueObj providerId);

    java.util.List<ProviderDomainAggregate> findAll();

    java.util.List<ProviderDomainAggregate> findByEnabled(Boolean enabled);

    boolean existsByNameAndIdNot(String name, ProviderIdDomainValueObj id);

    void deleteById(ProviderIdDomainValueObj providerId);
}