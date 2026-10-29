package com.drizzlepal.domains.auth.application.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.exception.RoleNameDuplicateException;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedException;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.auth.application.dto.CreateRoleAppDto;
import com.drizzlepal.domains.auth.application.dto.RoleAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateRoleAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.auth.domain.model.aggregate.Role;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.enums.RoleStatus;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePort;
import com.drizzlepal.domains.auth.domain.repository.RoleRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public class RoleAppServiceImpl implements RoleAppService, ApplicationService {

    private final RoleRepository roleRepository;

    private final AuthorizationAppService authorizationService;

    private final PermissionCachePort permissionCachePort;

    private final DomainLogger domainLogger;

    public RoleAppServiceImpl(RoleRepository roleRepository, AuthorizationAppService authorizationService,
            PermissionCachePort permissionCachePort, DomainLogger domainLogger) {
        this.roleRepository = roleRepository;
        this.authorizationService = authorizationService;
        this.permissionCachePort = permissionCachePort;
        this.domainLogger = domainLogger;
    }

    @Override
    public RoleAppDto create(CreateRoleAppDto command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.roles.create");
        ensureNameUnique(null, command.getName());
        RoleId id = new RoleId(command.getId());
        Set<PermissionId> permissionIds = mapPermissionIds(command.getPermissionIds());
        Role role = new Role(id, command.getName(), RoleStatus.ACTIVE, permissionIds);
        roleRepository.save(role);
        permissionCachePort.evictAll();
        domainLogger.operation("创建角色 roleId={} name={} status={}", id.getValue(), command.getName(),
                role.getStatus().name());
        return toResult(role);
    }

    @Override
    public RoleAppDto update(UpdateRoleAppDto command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.roles.update");
        RoleId id = new RoleId(command.getId());
        Role existed = roleRepository.findById(id).orElseThrow(() -> new EntityNotFoundAppException("角色不存在"));
        boolean builtIn = existed.isBuiltIn();
        ensureNameUnique(id, command.getName());
        Set<PermissionId> permissionIds = mapPermissionIds(command.getPermissionIds());
        Role role = new Role(id, command.getName(), existed.getStatus(), permissionIds);
        role.setBuiltIn(builtIn);
        roleRepository.save(role);
        permissionCachePort.evictAll();
        domainLogger.operation("更新角色 roleId={} name={} status={}", id.getValue(), command.getName(),
                role.getStatus().name());
        return toResult(role);
    }

    @Override
    public RoleAppDto findById(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.roles.detail");
        RoleId roleId = new RoleId(id);
        Role role = roleRepository.findById(roleId).orElseThrow(() -> new EntityNotFoundAppException("角色不存在"));
        return toResult(role);
    }

    @Override
    public List<RoleAppDto> findAll(String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.roles.all");
        return roleRepository.findAll().stream().map(this::toResult).toList();
    }

    @Override
    public PageResult<RoleAppDto> page(Pageable pageable, String keyword, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.roles.page");
        PageResult<Role> rolePage = roleRepository.findPage(pageable.getPage(), pageable.getSize(), keyword);
        List<RoleAppDto> records = rolePage.getRecords().stream().map(this::toResult).toList();
        return new PageResult<>(records, rolePage.getTotal(), rolePage.getPage(), rolePage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.roles.delete");
        RoleId roleId = new RoleId(id);
        Role role = roleRepository.findById(roleId).orElseThrow(() -> new EntityNotFoundAppException("角色不存在"));
        if (role.isBuiltIn() && !authorizationService.isResourceGranted(operatorId, "button.admin.builtin.delete")) {
            throw new BuiltInEntityProtectedException("角色", id);
        }
        roleRepository.deleteById(roleId);
        permissionCachePort.evictAll();
        domainLogger.operation("删除角色 roleId={}", roleId.getValue());
    }

    @Override
    public RoleAppDto activate(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "启用", Role::activate);
    }

    @Override
    public RoleAppDto deactivate(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "停用", Role::deactivate);
    }

    private RoleAppDto applyStatusTransition(String id, String operatorId, String action,
            java.util.function.Consumer<Role> transition) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.roles.update");
        RoleId roleId = new RoleId(id);
        Role role = roleRepository.findById(roleId).orElseThrow(() -> new EntityNotFoundAppException("角色不存在"));
        transition.accept(role);
        roleRepository.save(role);
        permissionCachePort.evictAll();
        domainLogger.operation("{}角色 roleId={} status={}", action, roleId.getValue(), role.getStatus().name());
        return toResult(role);
    }

    private void ensureNameUnique(RoleId id, String name) {
        if (roleRepository.existsByNameAndIdNot(name, id)) {
            throw new RoleNameDuplicateException(name);
        }
    }

    private static Set<PermissionId> mapPermissionIds(Set<String> ids) {
        if (ids == null) {
            return new LinkedHashSet<>();
        }
        Set<PermissionId> result = new LinkedHashSet<>();
        for (String id : ids) {
            result.add(new PermissionId(id));
        }
        return result;
    }

    private RoleAppDto toResult(Role role) {
        Set<String> permissionIds = new LinkedHashSet<>();
        for (PermissionId pid : role.getPermissionIds()) {
            permissionIds.add(pid.getValue());
        }
        return new RoleAppDto(role.getId().getValue(), role.getName(), role.getStatus().name(), permissionIds,
                role.getCreatedAt(), role.getUpdatedAt(), role.getCreatedBy(), role.getUpdatedBy(), role.isBuiltIn());
    }

}
