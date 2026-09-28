package com.drizzlepal.domains.auth.application.admin;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.application.admin.command.CreatePermissionCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdatePermissionCommand;
import com.drizzlepal.domains.auth.application.admin.result.PermissionResult;
import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundException;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.auth.application.query.PermissionQuery;
import com.drizzlepal.domains.auth.domain.exception.PermissionNameDuplicateException;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedException;
import com.drizzlepal.domains.auth.domain.model.aggregate.Permission;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePort;
import com.drizzlepal.domains.auth.domain.repository.PermissionRepository;

public class PermissionAdminServiceImpl extends AbstractApplicationService implements PermissionAdminService {

    private final PermissionRepository permissionRepository;

    private final PermissionQuery permissionQuery;

    private final AuthorizationService authorizationService;

    private final PermissionCachePort permissionCachePort;

    private final DomainLogger domainLogger;

    /**
     * 构造权限管理服务。
     *
     * @param permissionRepository
     *        权限仓储
     * @param permissionQuery
     *        权限查询
     * @param authorizationService
     *        授权服务
     * @param permissionCachePort
     *        权限缓存失效端口
     * @param domainLogger
     *        领域日志
     */
    public PermissionAdminServiceImpl(PermissionRepository permissionRepository, PermissionQuery permissionQuery,
            AuthorizationService authorizationService, PermissionCachePort permissionCachePort,
            DomainLogger domainLogger) {
        this.permissionRepository = permissionRepository;
        this.permissionQuery = permissionQuery;
        this.authorizationService = authorizationService;
        this.permissionCachePort = permissionCachePort;
        this.domainLogger = domainLogger;
    }

    @Override
    public PermissionResult create(CreatePermissionCommand command, String operatorId) {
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
    public PermissionResult update(UpdatePermissionCommand command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.permissions.update");
        PermissionId id = new PermissionId(command.getId());
        Permission existed = permissionRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("权限不存在"));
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
    public PermissionResult findById(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.permissions.detail");
        PermissionId permissionId = new PermissionId(id);
        Permission permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new EntityNotFoundException("权限不存在"));
        return toResult(permission);
    }

    @Override
    public List<PermissionResult> findAll(String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.permissions.all");
        return permissionRepository.findAll().stream().map(this::toResult).toList();
    }

    @Override
    public PageResult<PermissionResult> page(Pageable pageable, String keyword, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.permissions.page");
        PageResult<Permission> permissionPage = permissionQuery.findPage(pageable.getPage(), pageable.getSize(),
                keyword);
        List<PermissionResult> records = permissionPage.getRecords().stream().map(this::toResult).toList();
        return new PageResult<>(records, permissionPage.getTotal(), permissionPage.getPage(), permissionPage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.permissions.delete");
        PermissionId permissionId = new PermissionId(id);
        Permission permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new EntityNotFoundException("权限不存在"));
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

    private PermissionResult toResult(Permission permission) {
        Set<String> resourceIds = new LinkedHashSet<>();
        for (ResourceId rid : permission.getResourceIds()) {
            resourceIds.add(rid.getValue());
        }
        return new PermissionResult(permission.getId().getValue(), permission.getName(), resourceIds,
                permission.getCreatedAt(), permission.getUpdatedAt(), permission.getCreatedBy(),
                permission.getUpdatedBy(), permission.isBuiltIn());
    }

}
