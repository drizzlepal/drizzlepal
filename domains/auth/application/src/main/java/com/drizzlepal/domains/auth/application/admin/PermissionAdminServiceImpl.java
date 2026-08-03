package com.drizzlepal.domains.auth.application.admin;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.application.admin.command.CreatePermissionCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdatePermissionCommand;
import com.drizzlepal.domains.auth.application.admin.result.PermissionResult;
import com.drizzlepal.domains.auth.application.model.DomainApplicationPage;
import com.drizzlepal.domains.auth.application.model.Pageable;
import com.drizzlepal.domains.auth.application.query.PermissionQuery;
import com.drizzlepal.domains.auth.domain.model.aggregate.Permission;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.repository.PermissionRepository;

public class PermissionAdminServiceImpl implements PermissionAdminService {

    private final PermissionRepository permissionRepository;

    private final PermissionQuery permissionQuery;

    private final DomainLogger domainLogger;

    public PermissionAdminServiceImpl(PermissionRepository permissionRepository, PermissionQuery permissionQuery,
            DomainLogger domainLogger) {
        this.permissionRepository = permissionRepository;
        this.permissionQuery = permissionQuery;
        this.domainLogger = domainLogger;
    }

    @Override
    public PermissionResult create(CreatePermissionCommand command) {
        PermissionId id = new PermissionId(command.getId());
        Set<ResourceId> resourceIds = mapResourceIds(command.getResourceIds());
        Permission permission = new Permission(id, command.getName(), resourceIds);
        permissionRepository.save(permission);
        domainLogger.operation("创建权限 permissionId={} name={}", id.getValue(), command.getName());
        return toResult(permission);
    }

    @Override
    public PermissionResult update(UpdatePermissionCommand command) {
        PermissionId id = new PermissionId(command.getId());
        Permission permission = permissionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("权限不存在"));
        Set<ResourceId> resourceIds = mapResourceIds(command.getResourceIds());
        permission = new Permission(id, command.getName(), resourceIds);
        permissionRepository.save(permission);
        domainLogger.operation("更新权限 permissionId={} name={}", id.getValue(), command.getName());
        return toResult(permission);
    }

    @Override
    public PermissionResult findById(String id) {
        PermissionId permissionId = new PermissionId(id);
        Permission permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new IllegalArgumentException("权限不存在"));
        return toResult(permission);
    }

    @Override
    public List<PermissionResult> findAll() {
        return permissionRepository.findAll().stream().map(this::toResult).toList();
    }

    @Override
    public DomainApplicationPage<PermissionResult> page(Pageable pageable, String keyword) {
        DomainApplicationPage<Permission> permissionPage = permissionQuery.findPage(pageable.getPage(),
                pageable.getSize(), keyword);
        List<PermissionResult> records = permissionPage.getRecords().stream().map(this::toResult).toList();
        return new DomainApplicationPage<>(records, permissionPage.getTotal(), permissionPage.getPage(),
                permissionPage.getSize());
    }

    @Override
    public void delete(String id) {
        PermissionId permissionId = new PermissionId(id);
        permissionRepository.deleteById(permissionId);
        domainLogger.operation("删除权限 permissionId={}", permissionId.getValue());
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
        return new PermissionResult(permission.getId().getValue(), permission.getName(), resourceIds);
    }

}
