package com.drizzlepal.domains.agentic.domain.repository;

import com.drizzlepal.domains.agentic.domain.model.aggregate.Provider;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderId;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

public interface ProviderRepository extends DomainRepository<Provider, ProviderId> {

    Provider save(Provider provider);

    java.util.Optional<Provider> findById(ProviderId providerId);

    java.util.List<Provider> findAll();

    java.util.List<Provider> findByEnabled(Boolean enabled);

    boolean existsByNameAndIdNot(String name, ProviderId id);

    void deleteById(ProviderId providerId);
}