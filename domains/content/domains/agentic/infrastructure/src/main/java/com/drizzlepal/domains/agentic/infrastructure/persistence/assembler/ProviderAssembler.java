package com.drizzlepal.domains.agentic.infrastructure.persistence.assembler;

import com.drizzlepal.domains.agentic.domain.model.aggregate.Provider;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderId;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.ProviderDO;
import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

/** 提供商聚合与数据对象转换器。 */
public final class ProviderAssembler implements InfrastructureAssembler {

    private ProviderAssembler() {}

    /**
     * 将提供商聚合转换为数据对象。
     *
     * @param provider
     *        提供商聚合
     * @return 提供商数据对象
     */
    public static ProviderDO toDO(Provider provider) {
        ProviderDO providerDO = new ProviderDO();
        providerDO.setId(provider.getId().getValue().toString());
        providerDO.setName(provider.getName());
        providerDO.setBaseUrl(provider.getBaseUrl());
        providerDO.setApiKeyEncrypted(provider.getApiKeyEncrypted());
        providerDO.setDefaultModel(provider.getDefaultModel());
        providerDO.setEnabled(provider.getEnabled());
        providerDO.setCreatedBy(provider.getCreatedBy());
        providerDO.setCreatedAt(provider.getCreatedAt());
        providerDO.setUpdatedBy(provider.getUpdatedBy());
        providerDO.setUpdatedAt(provider.getUpdatedAt());
        providerDO.setDeletedBy(provider.getDeletedBy());
        providerDO.setDeletedAt(provider.getDeletedAt());
        providerDO.setDeleted(provider.isDeleted());
        return providerDO;
    }

    /**
     * 将提供商数据对象转换为聚合。
     *
     * @param providerDO
     *        提供商数据对象
     * @return 提供商聚合
     */
    public static Provider toDomain(ProviderDO providerDO) {
        Provider provider = new Provider(
                new ProviderId(java.util.UUID.fromString(providerDO.getId())),
                providerDO.getName(),
                providerDO.getBaseUrl(),
                providerDO.getApiKeyEncrypted(),
                providerDO.getDefaultModel(),
                providerDO.getEnabled());
        provider.setCreatedBy(providerDO.getCreatedBy());
        provider.setCreatedAt(providerDO.getCreatedAt());
        provider.setUpdatedBy(providerDO.getUpdatedBy());
        provider.setUpdatedAt(providerDO.getUpdatedAt());
        provider.setDeletedBy(providerDO.getDeletedBy());
        provider.setDeletedAt(providerDO.getDeletedAt());
        provider.setDeleted(Boolean.TRUE.equals(providerDO.getDeleted()));
        return provider;
    }
}