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
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedException;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePort;
import com.drizzlepal.domains.auth.domain.repository.ResourceRepository;
import com.drizzlepal.domains.auth.domain.port.TagInfo;
import com.drizzlepal.domains.auth.domain.port.TagQueryPort;

public class ResourceAdminServiceImpl extends AbstractApplicationService implements ResourceAdminService {

    private final ResourceRepository resourceRepository;

    private final ResourceQuery resourceQuery;

    private final AuthorizationService authorizationService;

    private final PermissionCachePort permissionCachePort;

    private final DomainLogger domainLogger;

    private final TagQueryPort tagQueryPort;

    /**
     * 构造资源管理服务。
     *
     * @param resourceRepository
     *        资源仓储
     * @param resourceQuery
     *        资源查询
     * @param authorizationService
     *        授权服务
     * @param permissionCachePort
     *        权限缓存失效端口
     * @param domainLogger
     *        领域日志
     * @param tagQueryPort
     *        标签查询端口
     */
    public ResourceAdminServiceImpl(ResourceRepository resourceRepository, ResourceQuery resourceQuery,
            AuthorizationService authorizationService, PermissionCachePort permissionCachePort,
            DomainLogger domainLogger, TagQueryPort tagQueryPort) {
        this.resourceRepository = resourceRepository;
        this.resourceQuery = resourceQuery;
        this.authorizationService = authorizationService;
        this.permissionCachePort = permissionCachePort;
        this.domainLogger = domainLogger;
        this.tagQueryPort = tagQueryPort;
    }

    @Override
    public ResourceResult create(CreateResourceCommand command, String operatorId) {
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
    public ResourceResult update(UpdateResourceCommand command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.resources.update");
        ensureTagExists(command.getTagId());
        ResourceId id = new ResourceId(command.getId());
        Resource existed = resourceRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("资源不存在"));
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
        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new EntityNotFoundException("资源不存在"));
        if (resource.isBuiltIn()
                && !authorizationService.isResourceGranted(operatorId, "button.admin.builtin.delete")) {
            throw new BuiltInEntityProtectedException("资源", id);
        }
        resourceRepository.deleteById(resourceId);
        permissionCachePort.evictAll();
        domainLogger.operation("删除资源 resourceId={}", resourceId.getValue());
    }

    private ResourceResult toResult(Resource resource) {
        return new ResourceResult(resource.getId().getValue(), resource.getType().name(), resource.getName(),
                resource.getCreatedAt(), resource.getUpdatedAt(), resource.getCreatedBy(), resource.getUpdatedBy(),
                resource.isBuiltIn(), resource.getTagId());
    }

    private void ensureTagExists(String tagId) {
        if (tagId == null || tagId.isBlank()) {
            return;
        }
        List<TagInfo> tags = tagQueryPort.findByIds(List.of(tagId));
        if (tags.isEmpty()) {
            throw new EntityNotFoundException("标签不存在");
        }
    }

}
