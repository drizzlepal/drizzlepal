package com.drizzlepal.domains.auth.application.service;

import java.util.List;
import java.util.Map;

import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.auth.application.dto.CreateResourceAppDto;
import com.drizzlepal.domains.auth.application.dto.ResourceAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateResourceAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.auth.domain.model.aggregate.ResourceDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.enums.ResourceTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedExceptionDomainException;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePortDomainPort;
import com.drizzlepal.domains.auth.domain.repository.ResourceRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public class ResourceAppServiceImpl implements ResourceAppService, ApplicationService {

    /**
     * 资源仓储
     */
    private final ResourceRepositoryDomainRepository resourceRepository;

    /**
     * 授权服务
     */
    private final AuthorizationAppService authorizationService;

    /**
     * 权限缓存端口
     */
    private final PermissionCachePortDomainPort permissionCachePort;

    /**
     * 领域日志
     */
    private final DomainLogger domainLogger;

    /**
     * 标签查询端口
     */
    private final TagQueryPortDomainPort tagQueryPort;

    /**
     * 构造资源应用服务。
     *
     * @param resourceRepository     资源仓储
     * @param authorizationService   授权应用服务
     * @param permissionCachePort    权限缓存端口
     * @param domainLogger           领域日志端口
     * @param tagQueryPort           标签查询端口
     */
    public ResourceAppServiceImpl(ResourceRepositoryDomainRepository resourceRepository,
            AuthorizationAppService authorizationService, PermissionCachePortDomainPort permissionCachePort,
            DomainLogger domainLogger, TagQueryPortDomainPort tagQueryPort) {
        this.resourceRepository = resourceRepository;
        this.authorizationService = authorizationService;
        this.permissionCachePort = permissionCachePort;
        this.domainLogger = domainLogger;
        this.tagQueryPort = tagQueryPort;
    }

    @Override
    public ResourceAppDto create(CreateResourceAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.resources.create");
        ensureTagExists(command.getTagId());
        ResourceIdDomainValueObj id = new ResourceIdDomainValueObj(command.getId());
        ResourceDomainAggregate resource = new ResourceDomainAggregate(id,
                ResourceTypeDomainEnum.valueOf(command.getType()), command.getName());
        resource.setTagId(command.getTagId());
        resourceRepository.save(resource);
        permissionCachePort.evictAll();
        domainLogger.trace(System.currentTimeMillis() - start, "创建资源",
                Map.of("resourceId", id.getValue(), "name", command.getName(), "type", command.getType()));
        return toResult(resource);
    }

    @Override
    public ResourceAppDto update(UpdateResourceAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.resources.update");
        ensureTagExists(command.getTagId());
        ResourceIdDomainValueObj id = new ResourceIdDomainValueObj(command.getId());
        ResourceDomainAggregate existed = resourceRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundAppException("资源不存在"));
        boolean builtIn = existed.isBuiltIn();
        ResourceDomainAggregate resource = new ResourceDomainAggregate(id,
                ResourceTypeDomainEnum.valueOf(command.getType()), command.getName());
        resource.setBuiltIn(builtIn);
        resource.setTagId(command.getTagId());
        resourceRepository.save(resource);
        permissionCachePort.evictAll();
        domainLogger.trace(System.currentTimeMillis() - start, "更新资源",
                Map.of("resourceId", id.getValue(), "name", command.getName(), "type", command.getType()));
        return toResult(resource);
    }

    @Override
    public ResourceAppDto findById(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.resources.detail");
        ResourceIdDomainValueObj resourceId = new ResourceIdDomainValueObj(id);
        ResourceDomainAggregate resource = resourceRepository.findById(resourceId)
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
        PageResult<ResourceDomainAggregate> resourcePage = resourceRepository.findPage(pageable.getPage(),
                pageable.getSize(), keyword);
        List<ResourceAppDto> records = resourcePage.getRecords().stream().map(this::toResult).toList();
        return new PageResult<>(records, resourcePage.getTotal(), resourcePage.getPage(), resourcePage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.resources.delete");
        ResourceIdDomainValueObj resourceId = new ResourceIdDomainValueObj(id);
        ResourceDomainAggregate resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new EntityNotFoundAppException("资源不存在"));
        if (resource.isBuiltIn()
                && !authorizationService.isResourceGranted(operatorId, "button.admin.builtin.delete")) {
            throw new BuiltInEntityProtectedExceptionDomainException("资源", id);
        }
        resourceRepository.deleteById(resourceId);
        permissionCachePort.evictAll();
        domainLogger.trace(System.currentTimeMillis() - start, "删除资源", Map.of("resourceId", resourceId.getValue()));
    }

    private ResourceAppDto toResult(ResourceDomainAggregate resource) {
        return new ResourceAppDto(resource.getId().getValue(), resource.getType().name(), resource.getName(),
                resource.getCreatedAt(), resource.getUpdatedAt(), resource.getCreatedBy(), resource.getUpdatedBy(),
                resource.isBuiltIn(), resource.getTagId());
    }

    private void ensureTagExists(String tagId) {
        if (tagId == null || tagId.isBlank()) {
            return;
        }
        List<TagInfoDomainValueObj> tags = tagQueryPort.findByIds(List.of(tagId));
        if (tags.isEmpty()) {
            throw new EntityNotFoundAppException("标签不存在");
        }
    }

}
