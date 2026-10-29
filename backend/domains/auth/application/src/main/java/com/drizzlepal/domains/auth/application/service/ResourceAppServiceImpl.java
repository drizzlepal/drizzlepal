package com.drizzlepal.domains.auth.application.service;

import java.util.List;

import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.auth.application.dto.CreateResourceAppDto;
import com.drizzlepal.domains.auth.application.dto.ResourceAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateResourceAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.auth.domain.model.aggregate.Resource;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.enums.ResourceType;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedException;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePort;
import com.drizzlepal.domains.auth.domain.repository.ResourceRepository;
import com.drizzlepal.domains.auth.domain.port.TagInfo;
import com.drizzlepal.domains.auth.domain.port.TagQueryPort;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public class ResourceAppServiceImpl implements ResourceAppService, ApplicationService {

    private final ResourceRepository resourceRepository;

    private final AuthorizationAppService authorizationService;

    private final PermissionCachePort permissionCachePort;

    private final DomainLogger domainLogger;

    private final TagQueryPort tagQueryPort;

    public ResourceAppServiceImpl(ResourceRepository resourceRepository, AuthorizationAppService authorizationService,
            PermissionCachePort permissionCachePort, DomainLogger domainLogger, TagQueryPort tagQueryPort) {
        this.resourceRepository = resourceRepository;
        this.authorizationService = authorizationService;
        this.permissionCachePort = permissionCachePort;
        this.domainLogger = domainLogger;
        this.tagQueryPort = tagQueryPort;
    }

    @Override
    public ResourceAppDto create(CreateResourceAppDto command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.resources.create");
        ensureTagExists(command.getTagId());
        ResourceId id = new ResourceId(command.getId());
        Resource resource = new Resource(id, ResourceType.valueOf(command.getType()), command.getName());
        resource.setTagId(command.getTagId());
        resourceRepository.save(resource);
        permissionCachePort.evictAll();
        domainLogger.operation("创建资源 resourceId={} name={} type={}", id.getValue(), command.getName(),
                command.getType());
        return toResult(resource);
    }

    @Override
    public ResourceAppDto update(UpdateResourceAppDto command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.resources.update");
        ensureTagExists(command.getTagId());
        ResourceId id = new ResourceId(command.getId());
        Resource existed = resourceRepository.findById(id).orElseThrow(() -> new EntityNotFoundAppException("资源不存在"));
        boolean builtIn = existed.isBuiltIn();
        Resource resource = new Resource(id, ResourceType.valueOf(command.getType()), command.getName());
        resource.setBuiltIn(builtIn);
        resource.setTagId(command.getTagId());
        resourceRepository.save(resource);
        permissionCachePort.evictAll();
        domainLogger.operation("更新资源 resourceId={} name={} type={}", id.getValue(), command.getName(),
                command.getType());
        return toResult(resource);
    }

    @Override
    public ResourceAppDto findById(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.resources.detail");
        ResourceId resourceId = new ResourceId(id);
        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new EntityNotFoundAppException("资源不存在"));
        return toResult(resource);
    }

    @Override
    public List<ResourceAppDto> findAll(String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.resources.all");
        return resourceRepository.findAll().stream().map(this::toResult).toList();
    }

    @Override
    public PageResult<ResourceAppDto> page(Pageable pageable, String keyword, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.resources.page");
        PageResult<Resource> resourcePage = resourceRepository.findPage(pageable.getPage(), pageable.getSize(),
                keyword);
        List<ResourceAppDto> records = resourcePage.getRecords().stream().map(this::toResult).toList();
        return new PageResult<>(records, resourcePage.getTotal(), resourcePage.getPage(), resourcePage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.resources.delete");
        ResourceId resourceId = new ResourceId(id);
        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new EntityNotFoundAppException("资源不存在"));
        if (resource.isBuiltIn()
                && !authorizationService.isResourceGranted(operatorId, "button.admin.builtin.delete")) {
            throw new BuiltInEntityProtectedException("资源", id);
        }
        resourceRepository.deleteById(resourceId);
        permissionCachePort.evictAll();
        domainLogger.operation("删除资源 resourceId={}", resourceId.getValue());
    }

    private ResourceAppDto toResult(Resource resource) {
        return new ResourceAppDto(resource.getId().getValue(), resource.getType().name(), resource.getName(),
                resource.getCreatedAt(), resource.getUpdatedAt(), resource.getCreatedBy(), resource.getUpdatedBy(),
                resource.isBuiltIn(), resource.getTagId());
    }

    private void ensureTagExists(String tagId) {
        if (tagId == null || tagId.isBlank()) {
            return;
        }
        List<TagInfo> tags = tagQueryPort.findByIds(List.of(tagId));
        if (tags.isEmpty()) {
            throw new EntityNotFoundAppException("标签不存在");
        }
    }

}
