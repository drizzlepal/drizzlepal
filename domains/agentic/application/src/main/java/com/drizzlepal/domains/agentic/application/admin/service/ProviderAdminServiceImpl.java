package com.drizzlepal.domains.agentic.application.admin.service;

import com.drizzlepal.domains.agentic.application.admin.command.CreateProviderCommand;
import com.drizzlepal.domains.agentic.application.admin.command.UpdateProviderCommand;
import com.drizzlepal.domains.agentic.application.admin.result.ProviderResult;
import com.drizzlepal.domains.agentic.domain.exception.ProviderNameDuplicateException;
import com.drizzlepal.domains.agentic.domain.model.aggregate.Provider;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderId;
import com.drizzlepal.domains.agentic.domain.repository.ProviderRepository;
import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.auth.domain.service.AuthorizationService;
import org.springframework.stereotype.Service;

import java.util.List;

/** 提供商管理服务实现。 */
@Service
public class ProviderAdminServiceImpl extends AbstractApplicationService implements ProviderAdminService {

    private final ProviderRepository providerRepository;
    private final AuthorizationService authorizationService;
    private final DomainLogger domainLogger;

    public ProviderAdminServiceImpl(ProviderRepository providerRepository,
                                    AuthorizationService authorizationService,
                                    DomainLogger domainLogger) {
        this.providerRepository = providerRepository;
        this.authorizationService = authorizationService;
        this.domainLogger = domainLogger;
    }

    @Override
    public ProviderResult create(CreateProviderCommand command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.agentic.providers.create");
        ensureProviderNameUnique(null, command.name());
        Provider provider = Provider.create(
                command.name(),
                command.baseUrl(),
                command.apiKey(),
                command.defaultModel());
        providerRepository.save(provider);
        domainLogger.operation("创建提供商 providerId={} name={}", provider.getId().getValue(), command.name());
        return toResult(provider);
    }

    @Override
    public ProviderResult update(UpdateProviderCommand command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.agentic.providers.update");
        ProviderId id = new ProviderId(java.util.UUID.fromString(command.getId()));
        Provider existed = providerRepository.findById(id)
                .orElseThrow(() -> new ProviderNotFoundException(id));
        ensureProviderNameUnique(id, command.name());
        provider.update(
                command.name(),
                command.baseUrl(),
                command.apiKey(),
                command.defaultModel());
        providerRepository.save(provider);
        domainLogger.operation("更新提供商 providerId={} name={}", id.getValue(), command.name());
        return toResult(provider);
    }

    @Override
    public ProviderResult findById(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.agentic.providers.detail");
        ProviderId providerId = new ProviderId(java.util.UUID.fromString(id));
        Provider provider = providerRepository.findById(providerId)
                .orElseThrow(() -> new ProviderNotFoundException(providerId));
        return toResult(provider);
    }

    @Override
    public List<ProviderResult> findAll(String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.agentic.providers.all");
        return providerRepository.findAll().stream()
                .map(this::toResult)
                .toList();
    }

    @Override
    public PageResult<ProviderResult> page(Pageable pageable, String keyword, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.agentic.providers.page");
        // For simplicity, we're implementing a basic page without keyword search
        // In a real implementation, we would add search capability to the repository
        List<ProviderResult> allResults = providerRepository.findAll().stream()
                .map(this::toResult)
                .toList();
        
        int start = pageable.getPage() * pageable.getSize();
        int end = Math.min(start + pageable.getSize(), allResults.size());
        List<ProviderResult> pageResults = allResults.subList(start, end);
        
        return new PageResult<>(pageResults, allResults.size(), pageable.getPage(), pageable.getSize());
    }

    @Override
    public void deleteById(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.agentic.providers.delete");
        ProviderId providerId = new ProviderId(java.util.UUID.fromString(id));
        providerRepository.findById(providerId)
                .orElseThrow(() -> new ProviderNotFoundException(providerId))
                .delete();
        providerRepository.deleteById(providerId);
        domainLogger.operation("删除提供商 providerId={}", id);
    }

    private ProviderResult toResult(Provider provider) {
        return new ProviderResult(
                provider.getId().getValue(),
                provider.getName(),
                provider.getBaseUrl(),
                provider.getDefaultModel(),
                provider.getEnabled(),
                provider.getCreatedBy(),
                provider.getCreatedAt(),
                provider.getUpdatedBy(),
                provider.getUpdatedAt());
    }

    private void ensureProviderNameUnique(ProviderId excludeId, String name) {
        if (providerRepository.existsByNameAndIdNot(name, excludeId)) {
            throw new ProviderNameDuplicateException(name);
        }
    }
}