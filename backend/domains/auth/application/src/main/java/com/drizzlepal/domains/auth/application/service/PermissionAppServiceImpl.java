package com.drizzlepal.domains.auth.application.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.auth.application.dto.CreatePermissionAppDto;
import com.drizzlepal.domains.auth.application.dto.PermissionAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdatePermissionAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.auth.domain.exception.PermissionNameDuplicateExceptionDomainException;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.aggregate.PermissionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePortDomainPort;
import com.drizzlepal.domains.auth.domain.repository.PermissionRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public class PermissionAppServiceImpl implements PermissionAppService, ApplicationService {

    /**
     * 权限仓储
     */
    private final PermissionRepositoryDomainRepository permissionRepository;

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
     * 构造权限应用服务。
     *
     * @param permissionRepository   权限仓储
     * @param authorizationService   授权应用服务
     * @param permissionCachePort    权限缓存端口
     * @param domainLogger           领域日志端口
     */
    public PermissionAppServiceImpl(PermissionRepositoryDomainRepository permissionRepository,
            AuthorizationAppService authorizationService, PermissionCachePortDomainPort permissionCachePort,
            DomainLogger domainLogger) {
        this.permissionRepository = permissionRepository;
        this.authorizationService = authorizationService;
        this.permissionCachePort = permissionCachePort;
        this.domainLogger = domainLogger;
    }

    @Override
    public PermissionAppDto create(CreatePermissionAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.permissions.create");
        ensureNameUnique(null, command.getName());
        PermissionIdDomainValueObj id = new PermissionIdDomainValueObj(command.getId());
        Set<ResourceIdDomainValueObj> resourceIds = mapResourceIds(command.getResourceIds());
        PermissionDomainAggregate permission = new PermissionDomainAggregate(id, command.getName(), resourceIds);
        permissionRepository.save(permission);
        permissionCachePort.evictAll();
        domainLogger.trace(System.currentTimeMillis() - start, "创建权限",
                Map.of("permissionId", id.getValue(), "name", command.getName()));
        return toResult(permission);
    }

    @Override
    public PermissionAppDto update(UpdatePermissionAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.permissions.update");
        PermissionIdDomainValueObj id = new PermissionIdDomainValueObj(command.getId());
        PermissionDomainAggregate existed = permissionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundAppException("权限不存在"));
        boolean builtIn = existed.isBuiltIn();
        ensureNameUnique(id, command.getName());
        Set<ResourceIdDomainValueObj> resourceIds = mapResourceIds(command.getResourceIds());
        PermissionDomainAggregate permission = new PermissionDomainAggregate(id, command.getName(), resourceIds);
        permission.setBuiltIn(builtIn);
        permissionRepository.save(permission);
        permissionCachePort.evictAll();
        domainLogger.trace(System.currentTimeMillis() - start, "更新权限",
                Map.of("permissionId", id.getValue(), "name", command.getName()));
        return toResult(permission);
    }

    @Override
    public PermissionAppDto findById(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.permissions.detail");
        PermissionIdDomainValueObj permissionId = new PermissionIdDomainValueObj(id);
        PermissionDomainAggregate permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new EntityNotFoundAppException("权限不存在"));
        return toResult(permission);
    }

    @Override
    public List<PermissionAppDto> findAll(String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.permissions.all");
        return permissionRepository.findAll().stream().map(this::toResult).toList();
    }

    @Override
    public PageResult<PermissionAppDto> page(Pageable pageable, String keyword, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.permissions.page");
        PageResult<PermissionDomainAggregate> permissionPage = permissionRepository.findPage(pageable.getPage(),
                pageable.getSize(), keyword);
        List<PermissionAppDto> records = permissionPage.getRecords().stream().map(this::toResult).toList();
        return new PageResult<>(records, permissionPage.getTotal(), permissionPage.getPage(), permissionPage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.permissions.delete");
        PermissionIdDomainValueObj permissionId = new PermissionIdDomainValueObj(id);
        PermissionDomainAggregate permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new EntityNotFoundAppException("权限不存在"));
        if (permission.isBuiltIn()
                && !authorizationService.isResourceGranted(operatorId, "button.admin.builtin.delete")) {
            throw new BuiltInEntityProtectedExceptionDomainException("权限", id);
        }
        permissionRepository.deleteById(permissionId);
        permissionCachePort.evictAll();
        domainLogger.trace(System.currentTimeMillis() - start, "删除权限", Map.of("permissionId", permissionId.getValue()));
    }

    private void ensureNameUnique(PermissionIdDomainValueObj id, String name) {
        if (permissionRepository.existsByNameAndIdNot(name, id)) {
            throw new PermissionNameDuplicateExceptionDomainException(name);
        }
    }

    private static Set<ResourceIdDomainValueObj> mapResourceIds(Set<String> ids) {
        if (ids == null) {
            return new LinkedHashSet<>();
        }
        Set<ResourceIdDomainValueObj> result = new LinkedHashSet<>();
        for (String id : ids) {
            result.add(new ResourceIdDomainValueObj(id));
        }
        return result;
    }

    private PermissionAppDto toResult(PermissionDomainAggregate permission) {
        Set<String> resourceIds = new LinkedHashSet<>();
        for (ResourceIdDomainValueObj rid : permission.getResourceIds()) {
            resourceIds.add(rid.getValue());
        }
        return new PermissionAppDto(permission.getId().getValue(), permission.getName(), resourceIds,
                permission.getCreatedAt(), permission.getUpdatedAt(), permission.getCreatedBy(),
                permission.getUpdatedBy(), permission.isBuiltIn());
    }

}
