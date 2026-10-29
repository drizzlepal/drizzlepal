package com.drizzlepal.domains.auth.application.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.auth.application.dto.CreatePermissionAppDto;
import com.drizzlepal.domains.auth.application.dto.PermissionAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdatePermissionAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.auth.domain.exception.PermissionNameDuplicateException;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedException;
import com.drizzlepal.domains.auth.domain.model.aggregate.Permission;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePort;
import com.drizzlepal.domains.auth.domain.repository.PermissionRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public class PermissionAppServiceImpl implements PermissionAppService, ApplicationService {

    private final PermissionRepository permissionRepository;

    private final AuthorizationAppService authorizationService;

    private final PermissionCachePort permissionCachePort;

    private final DomainLogger domainLogger;

    public PermissionAppServiceImpl(PermissionRepository permissionRepository,
            AuthorizationAppService authorizationService, PermissionCachePort permissionCachePort,
            DomainLogger domainLogger) {
        this.permissionRepository = permissionRepository;
        this.authorizationService = authorizationService;
        this.permissionCachePort = permissionCachePort;
        this.domainLogger = domainLogger;
    }

    @Override
    public PermissionAppDto create(CreatePermissionAppDto command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.permissions.create");
        ensureNameUnique(null, command.getName());
        PermissionId id = new PermissionId(command.getId());
        Set<ResourceId> resourceIds = mapResourceIds(command.getResourceIds());
        Permission permission = new Permission(id, command.getName(), resourceIds);
        permissionRepository.save(permission);
        permissionCachePort.evictAll();
        domainLogger.operation("创建权限 permissionId={} name={}", id.getValue(), command.getName());
        return toResult(permission);
    }

    @Override
    public PermissionAppDto update(UpdatePermissionAppDto command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.permissions.update");
        PermissionId id = new PermissionId(command.getId());
        Permission existed = permissionRepository.findById(id).orElseThrow(() -> new EntityNotFoundAppException("权限不存在"));
        boolean builtIn = existed.isBuiltIn();
        ensureNameUnique(id, command.getName());
        Set<ResourceId> resourceIds = mapResourceIds(command.getResourceIds());
        Permission permission = new Permission(id, command.getName(), resourceIds);
        permission.setBuiltIn(builtIn);
        permissionRepository.save(permission);
        permissionCachePort.evictAll();
        domainLogger.operation("更新权限 permissionId={} name={}", id.getValue(), command.getName());
        return toResult(permission);
    }

    @Override
    public PermissionAppDto findById(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.permissions.detail");
        PermissionId permissionId = new PermissionId(id);
        Permission permission = permissionRepository.findById(permissionId)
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
        PageResult<Permission> permissionPage = permissionRepository.findPage(pageable.getPage(), pageable.getSize(),
                keyword);
        List<PermissionAppDto> records = permissionPage.getRecords().stream().map(this::toResult).toList();
        return new PageResult<>(records, permissionPage.getTotal(), permissionPage.getPage(), permissionPage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.permissions.delete");
        PermissionId permissionId = new PermissionId(id);
        Permission permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new EntityNotFoundAppException("权限不存在"));
        if (permission.isBuiltIn()
                && !authorizationService.isResourceGranted(operatorId, "button.admin.builtin.delete")) {
            throw new BuiltInEntityProtectedException("权限", id);
        }
        permissionRepository.deleteById(permissionId);
        permissionCachePort.evictAll();
        domainLogger.operation("删除权限 permissionId={}", permissionId.getValue());
    }

    private void ensureNameUnique(PermissionId id, String name) {
        if (permissionRepository.existsByNameAndIdNot(name, id)) {
            throw new PermissionNameDuplicateException(name);
        }
    }

    private static Set<ResourceId> mapResourceIds(Set<String> ids) {
        if (ids == null) {
            return new LinkedHashSet<>();
        }
        Set<ResourceId> result = new LinkedHashSet<>();
        for (String id : ids) {
            result.add(new ResourceId(id));
        }
        return result;
    }

    private PermissionAppDto toResult(Permission permission) {
        Set<String> resourceIds = new LinkedHashSet<>();
        for (ResourceId rid : permission.getResourceIds()) {
            resourceIds.add(rid.getValue());
        }
        return new PermissionAppDto(permission.getId().getValue(), permission.getName(), resourceIds,
                permission.getCreatedAt(), permission.getUpdatedAt(), permission.getCreatedBy(),
                permission.getUpdatedBy(), permission.isBuiltIn());
    }

}
