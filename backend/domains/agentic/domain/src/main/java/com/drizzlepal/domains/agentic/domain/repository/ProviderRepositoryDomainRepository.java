package com.drizzlepal.domains.agentic.domain.repository;

import com.drizzlepal.domains.agentic.domain.model.aggregate.ProviderDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

public interface ProviderRepositoryDomainRepository extends DomainRepository {

    /** 保存提供商。 */
    ProviderDomainAggregate save(ProviderDomainAggregate provider);

    /** 按 ID 查找提供商。 */
    java.util.Optional<ProviderDomainAggregate> findById(ProviderIdDomainValueObj providerId);

    /** 查找所有提供商。 */
    java.util.List<ProviderDomainAggregate> findAll();

    /** 按启用状态查找提供商列表。 */
    java.util.List<ProviderDomainAggregate> findByEnabled(Boolean enabled);

    /** 判断名称是否已存在（排除指定 ID）。 */
    boolean existsByNameAndIdNot(String name, ProviderIdDomainValueObj id);

    /** 按 ID 删除提供商。 */
    void deleteById(ProviderIdDomainValueObj providerId);
}