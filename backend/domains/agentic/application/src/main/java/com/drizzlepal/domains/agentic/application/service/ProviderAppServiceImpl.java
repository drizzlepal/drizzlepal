package com.drizzlepal.domains.agentic.application.service;

import com.drizzlepal.domains.agentic.application.dto.CreateProviderAppDto;
import com.drizzlepal.domains.agentic.application.dto.ProviderAppDto;
import com.drizzlepal.domains.agentic.application.dto.UpdateProviderAppDto;
import com.drizzlepal.domains.agentic.application.port.AgenticAuthorizationAppPort;
import com.drizzlepal.domains.agentic.domain.exception.ProviderNameDuplicateExceptionDomainException;
import com.drizzlepal.domains.agentic.domain.exception.ProviderNotFoundExceptionDomainException;
import com.drizzlepal.domains.agentic.domain.model.aggregate.ProviderDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.repository.ProviderRepositoryDomainRepository;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

import java.util.List;
import java.util.Map;

import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 提供商管理服务实现。 */
public class ProviderAppServiceImpl implements ProviderAppService, ApplicationService {

    /**
     * 提供商仓储
     */
    private final ProviderRepositoryDomainRepository providerRepository;
    /**
     * 授权端口
     */
    private final AgenticAuthorizationAppPort authorizationPort;
    /**
     * 领域日志
     */
    private final DomainLogger domainLogger;

    /**
     * 构造提供商管理服务。
     *
     * @param providerRepository 提供商仓储
     * @param authorizationPort  授权端口
     * @param domainLogger       领域日志
     */
    public ProviderAppServiceImpl(ProviderRepositoryDomainRepository providerRepository,
            AgenticAuthorizationAppPort authorizationPort, DomainLogger domainLogger) {
        this.providerRepository = providerRepository;
        this.authorizationPort = authorizationPort;
        this.domainLogger = domainLogger;
    }

    @Override
    public ProviderAppDto create(CreateProviderAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationPort.ensureResourceGranted(operatorId, "api.agentic.providers.create");
        ensureProviderNameUnique(null, command.getName());
        ProviderDomainAggregate provider = ProviderDomainAggregate.create(command.getName(), command.getBaseUrl(),
                command.getApiKey(), command.getDefaultModel());
        providerRepository.save(provider);
        domainLogger.trace(System.currentTimeMillis() - start, "创建提供商",
                Map.of("providerId", provider.getId().getValue(), "name", command.getName()));
        return toResult(provider);
    }

    @Override
    public ProviderAppDto update(UpdateProviderAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationPort.ensureResourceGranted(operatorId, "api.agentic.providers.update");
        ProviderIdDomainValueObj id = new ProviderIdDomainValueObj(java.util.UUID.fromString(command.getId()));
        ProviderDomainAggregate provider = providerRepository.findById(id)
                .orElseThrow(() -> new ProviderNotFoundExceptionDomainException(id));
        ensureProviderNameUnique(id, command.getName());
        provider.update(command.getName(), command.getBaseUrl(), command.getApiKey(), command.getDefaultModel());
        providerRepository.save(provider);
        domainLogger.trace(System.currentTimeMillis() - start, "更新提供商",
                Map.of("providerId", id.getValue(), "name", command.getName()));
        return toResult(provider);
    }

    @Override
    public ProviderAppDto findById(String id, String operatorId) {
        authorizationPort.ensureResourceGranted(operatorId, "api.agentic.providers.detail");
        ProviderIdDomainValueObj providerId = new ProviderIdDomainValueObj(java.util.UUID.fromString(id));
        ProviderDomainAggregate provider = providerRepository.findById(providerId)
                .orElseThrow(() -> new ProviderNotFoundExceptionDomainException(providerId));
        return toResult(provider);
    }

    @Override
    public List<ProviderAppDto> findAll(String operatorId) {
        authorizationPort.ensureResourceGranted(operatorId, "api.agentic.providers.all");
        return providerRepository.findAll().stream().map(this::toResult).toList();
    }

    @Override
    public PageResult<ProviderAppDto> page(Pageable pageable, String keyword, String operatorId) {
        authorizationPort.ensureResourceGranted(operatorId, "api.agentic.providers.page");
        // For simplicity, we're implementing a basic page without keyword search
        // In a real implementation, we would add search capability to the repository
        List<ProviderAppDto> allResults = providerRepository.findAll().stream().map(this::toResult).toList();

        int start = pageable.getPage() * pageable.getSize();
        int end = Math.min(start + pageable.getSize(), allResults.size());
        List<ProviderAppDto> pageResults = allResults.subList(start, end);

        return new PageResult<>(pageResults, allResults.size(), pageable.getPage(), pageable.getSize());
    }

    @Override
    public void deleteById(String id, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationPort.ensureResourceGranted(operatorId, "api.agentic.providers.delete");
        ProviderIdDomainValueObj providerId = new ProviderIdDomainValueObj(java.util.UUID.fromString(id));
        providerRepository.findById(providerId)
                .orElseThrow(() -> new ProviderNotFoundExceptionDomainException(providerId)).delete();
        providerRepository.deleteById(providerId);
        domainLogger.trace(System.currentTimeMillis() - start, "删除提供商", Map.of("providerId", id));
    }

    private ProviderAppDto toResult(ProviderDomainAggregate provider) {
        return new ProviderAppDto(provider.getId().getValue(), provider.getName(), provider.getBaseUrl(),
                provider.getDefaultModel(), provider.getEnabled(), provider.getCreatedBy(), provider.getCreatedAt(),
                provider.getUpdatedBy(), provider.getUpdatedAt());
    }

    private void ensureProviderNameUnique(ProviderIdDomainValueObj excludeId, String name) {
        if (providerRepository.existsByNameAndIdNot(name, excludeId)) {
            throw new ProviderNameDuplicateExceptionDomainException(name);
        }
    }
}