package com.drizzlepal.domains.auth.application.admin;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;

import java.util.List;

import com.drizzlepal.domains.auth.application.admin.command.CreateResourceCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateResourceCommand;
import com.drizzlepal.domains.auth.application.admin.result.ResourceResult;
import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundException;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.auth.application.query.ResourceQuery;
import com.drizzlepal.domains.auth.domain.model.aggregate.Resource;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.enums.ResourceType;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.repository.ResourceRepository;

public class ResourceAdminServiceImpl extends AbstractApplicationService implements ResourceAdminService {

    private final ResourceRepository resourceRepository;

    private final ResourceQuery resourceQuery;

    private final AuthorizationService authorizationService;

    private final DomainLogger domainLogger;

    public ResourceAdminServiceImpl(ResourceRepository resourceRepository, ResourceQuery resourceQuery,
            AuthorizationService authorizationService, DomainLogger domainLogger) {
        this.resourceRepository = resourceRepository;
        this.resourceQuery = resourceQuery;
        this.authorizationService = authorizationService;
        this.domainLogger = domainLogger;
    }

    @Override
    public ResourceResult create(CreateResourceCommand command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.resources.create");
        ResourceId id = new ResourceId(command.getId());
        Resource resource = new Resource(id, ResourceType.valueOf(command.getType()), command.getName());
        resourceRepository.save(resource);
        domainLogger.operation("创建资源 resourceId={} name={} type={}", id.getValue(), command.getName(),
                command.getType());
        return toResult(resource);
    }

    @Override
    public ResourceResult update(UpdateResourceCommand command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.resources.update");
        ResourceId id = new ResourceId(command.getId());
        Resource resource = resourceRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("资源不存在"));
        resource = new Resource(id, ResourceType.valueOf(command.getType()), command.getName());
        resourceRepository.save(resource);
        domainLogger.operation("更新资源 resourceId={} name={} type={}", id.getValue(), command.getName(),
                command.getType());
        return toResult(resource);
    }

    @Override
    public ResourceResult findById(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.resources.detail");
        ResourceId resourceId = new ResourceId(id);
        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new EntityNotFoundException("资源不存在"));
        return toResult(resource);
    }

    @Override
    public List<ResourceResult> findAll(String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.resources.all");
        return resourceRepository.findAll().stream().map(this::toResult).toList();
    }

    @Override
    public PageResult<ResourceResult> page(Pageable pageable, String keyword, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.resources.page");
        PageResult<Resource> resourcePage = resourceQuery.findPage(pageable.getPage(), pageable.getSize(), keyword);
        List<ResourceResult> records = resourcePage.getRecords().stream().map(this::toResult).toList();
        return new PageResult<>(records, resourcePage.getTotal(), resourcePage.getPage(), resourcePage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.resources.delete");
        ResourceId resourceId = new ResourceId(id);
        resourceRepository.deleteById(resourceId);
        domainLogger.operation("删除资源 resourceId={}", resourceId.getValue());
    }

    private ResourceResult toResult(Resource resource) {
        return new ResourceResult(resource.getId().getValue(), resource.getType().name(), resource.getName(),
                resource.getCreatedAt(), resource.getUpdatedAt(), resource.getCreatedBy(), resource.getUpdatedBy());
    }

}
