package com.drizzlepal.domains.auth.application.admin;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.exception.RoleNameDuplicateException;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedException;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.application.admin.command.CreateRoleCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateRoleCommand;
import com.drizzlepal.domains.auth.application.admin.result.RoleResult;
import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundException;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.auth.application.query.RoleQuery;
import com.drizzlepal.domains.auth.domain.model.aggregate.Role;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.enums.RoleStatus;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePort;
import com.drizzlepal.domains.auth.domain.repository.RoleRepository;

public class RoleAdminServiceImpl extends AbstractApplicationService implements RoleAdminService {

    private final RoleRepository roleRepository;

    private final RoleQuery roleQuery;

    private final AuthorizationService authorizationService;

    private final PermissionCachePort permissionCachePort;

    private final DomainLogger domainLogger;

    /**
     * 构造角色管理服务。
     *
     * @param roleRepository
     *        角色仓储
     * @param roleQuery
     *        角色查询
     * @param authorizationService
     *        授权服务
     * @param permissionCachePort
     *        权限缓存失效端口
     * @param domainLogger
     *        领域日志
     */
    public RoleAdminServiceImpl(RoleRepository roleRepository, RoleQuery roleQuery,
            AuthorizationService authorizationService, PermissionCachePort permissionCachePort,
            DomainLogger domainLogger) {
        this.roleRepository = roleRepository;
        this.roleQuery = roleQuery;
        this.authorizationService = authorizationService;
        this.permissionCachePort = permissionCachePort;
        this.domainLogger = domainLogger;
    }

    @Override
    public RoleResult create(CreateRoleCommand command, String operatorId) {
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
    public RoleResult update(UpdateRoleCommand command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.roles.update");
        RoleId id = new RoleId(command.getId());
        Role existed = roleRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("角色不存在"));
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
    public RoleResult findById(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.roles.detail");
        RoleId roleId = new RoleId(id);
        Role role = roleRepository.findById(roleId).orElseThrow(() -> new EntityNotFoundException("角色不存在"));
        return toResult(role);
    }

    @Override
    public List<RoleResult> findAll(String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.roles.all");
        return roleRepository.findAll().stream().map(this::toResult).toList();
    }

    @Override
    public PageResult<RoleResult> page(Pageable pageable, String keyword, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.roles.page");
        PageResult<Role> rolePage = roleQuery.findPage(pageable.getPage(), pageable.getSize(), keyword);
        List<RoleResult> records = rolePage.getRecords().stream().map(this::toResult).toList();
        return new PageResult<>(records, rolePage.getTotal(), rolePage.getPage(), rolePage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.roles.delete");
        RoleId roleId = new RoleId(id);
        Role role = roleRepository.findById(roleId).orElseThrow(() -> new EntityNotFoundException("角色不存在"));
        if (role.isBuiltIn() && !authorizationService.isResourceGranted(operatorId, "button.admin.builtin.delete")) {
            throw new BuiltInEntityProtectedException("角色", id);
        }
        roleRepository.deleteById(roleId);
        permissionCachePort.evictAll();
        domainLogger.operation("删除角色 roleId={}", roleId.getValue());
    }

    @Override
    public RoleResult activate(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "启用", Role::activate);
    }

    @Override
    public RoleResult deactivate(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "停用", Role::deactivate);
    }

    private RoleResult applyStatusTransition(String id, String operatorId, String action,
            java.util.function.Consumer<Role> transition) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.roles.update");
        RoleId roleId = new RoleId(id);
        Role role = roleRepository.findById(roleId).orElseThrow(() -> new EntityNotFoundException("角色不存在"));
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

    private RoleResult toResult(Role role) {
        Set<String> permissionIds = new LinkedHashSet<>();
        for (PermissionId pid : role.getPermissionIds()) {
            permissionIds.add(pid.getValue());
        }
        return new RoleResult(role.getId().getValue(), role.getName(), role.getStatus().name(), permissionIds,
                role.getCreatedAt(), role.getUpdatedAt(), role.getCreatedBy(), role.getUpdatedBy(), role.isBuiltIn());
    }

}
