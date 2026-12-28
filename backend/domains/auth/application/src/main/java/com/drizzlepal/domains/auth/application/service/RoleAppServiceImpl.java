package com.drizzlepal.domains.auth.application.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.exception.RoleNameDuplicateExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.auth.application.dto.CreateRoleAppDto;
import com.drizzlepal.domains.auth.application.dto.RoleAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateRoleAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.auth.domain.model.aggregate.RoleDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.enums.RoleStatusDomainEnum;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePortDomainPort;
import com.drizzlepal.domains.auth.domain.repository.RoleRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.port.BuiltInEntityDeleteGuardAppPort;

public class RoleAppServiceImpl implements RoleAppService {

    /**
     * 角色仓储
     */
    private final RoleRepositoryDomainRepository roleRepository;

    /**
     * 授权服务
     */
    private final AuthorizationAppService authorizationService;

    /**
     * 内置实体删除守卫
     */
    private final BuiltInEntityDeleteGuardAppPort builtInEntityDeleteGuard;

    /**
     * 权限缓存端口
     */
    private final PermissionCachePortDomainPort permissionCachePort;

    /**
     * 领域日志
     */
    private final DomainLogger domainLogger;

    /**
     * 构造角色应用服务。
     *
     * @param roleRepository             角色仓储
     * @param authorizationService       授权应用服务
     * @param builtInEntityDeleteGuard   内置实体删除守卫
     * @param permissionCachePort        权限缓存端口
     * @param domainLogger               领域日志端口
     */
    public RoleAppServiceImpl(RoleRepositoryDomainRepository roleRepository,
            AuthorizationAppService authorizationService,
            BuiltInEntityDeleteGuardAppPort builtInEntityDeleteGuard,
            PermissionCachePortDomainPort permissionCachePort, DomainLogger domainLogger) {
        this.roleRepository = roleRepository;
        this.authorizationService = authorizationService;
        this.builtInEntityDeleteGuard = builtInEntityDeleteGuard;
        this.permissionCachePort = permissionCachePort;
        this.domainLogger = domainLogger;
    }

    @Override
    public RoleAppDto create(CreateRoleAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        ensureNameUnique(null, command.getName());
        RoleIdDomainValueObj id = new RoleIdDomainValueObj(command.getId());
        Set<PermissionIdDomainValueObj> permissionIds = mapPermissionIds(command.getPermissionIds());
        RoleDomainAggregate role = new RoleDomainAggregate(id, command.getName(), RoleStatusDomainEnum.ACTIVE,
                permissionIds);
        roleRepository.save(role);
        permissionCachePort.evictAll();
        domainLogger.trace(start, "创建角色",
                Map.of("roleId", id.getValue(), "name", command.getName(), "status", role.getStatus().name()));
        return toResult(role);
    }

    @Override
    public RoleAppDto update(UpdateRoleAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        RoleIdDomainValueObj id = new RoleIdDomainValueObj(command.getId());
        RoleDomainAggregate existed = roleRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundAppException("角色不存在"));
        boolean builtIn = existed.isBuiltIn();
        ensureNameUnique(id, command.getName());
        Set<PermissionIdDomainValueObj> permissionIds = mapPermissionIds(command.getPermissionIds());
        RoleDomainAggregate role = new RoleDomainAggregate(id, command.getName(), existed.getStatus(), permissionIds);
        role.setBuiltIn(builtIn);
        roleRepository.save(role);
        permissionCachePort.evictAll();
        domainLogger.trace(start, "更新角色",
                Map.of("roleId", id.getValue(), "name", command.getName(), "status", role.getStatus().name()));
        return toResult(role);
    }

    @Override
    public RoleAppDto findById(String id, String operatorId) {
        RoleIdDomainValueObj roleId = new RoleIdDomainValueObj(id);
        RoleDomainAggregate role = roleRepository.findById(roleId)
                .orElseThrow(() -> new EntityNotFoundAppException("角色不存在"));
        return toResult(role);
    }

    @Override
    public List<RoleAppDto> findAll(String operatorId) {
        return roleRepository.findAll().stream().map(this::toResult).toList();
    }

    @Override
    public PageResult<RoleAppDto> page(Pageable pageable, String keyword, String operatorId) {
        PageResult<RoleDomainAggregate> rolePage = roleRepository.findPage(pageable.getPage(), pageable.getSize(),
                keyword);
        List<RoleAppDto> records = rolePage.getRecords().stream().map(this::toResult).toList();
        return new PageResult<>(records, rolePage.getTotal(), rolePage.getPage(), rolePage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        long start = System.currentTimeMillis();
        RoleIdDomainValueObj roleId = new RoleIdDomainValueObj(id);
        RoleDomainAggregate role = roleRepository.findById(roleId)
                .orElseThrow(() -> new EntityNotFoundAppException("角色不存在"));
        if (role.isBuiltIn()) {
            builtInEntityDeleteGuard.checkAccess();
        }
        roleRepository.deleteById(roleId);
        permissionCachePort.evictAll();
        domainLogger.trace(start, "删除角色", Map.of("roleId", roleId.getValue()));
    }

    @Override
    public RoleAppDto activate(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "启用", RoleDomainAggregate::activate);
    }

    @Override
    public RoleAppDto deactivate(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "停用", RoleDomainAggregate::deactivate);
    }

    private RoleAppDto applyStatusTransition(String id, String operatorId, String action,
            java.util.function.Consumer<RoleDomainAggregate> transition) {
        long start = System.currentTimeMillis();
        RoleIdDomainValueObj roleId = new RoleIdDomainValueObj(id);
        RoleDomainAggregate role = roleRepository.findById(roleId)
                .orElseThrow(() -> new EntityNotFoundAppException("角色不存在"));
        transition.accept(role);
        roleRepository.save(role);
        permissionCachePort.evictAll();
        domainLogger.trace(start, action + "角色",
                Map.of("roleId", roleId.getValue(), "status", role.getStatus().name()));
        return toResult(role);
    }

    private void ensureNameUnique(RoleIdDomainValueObj id, String name) {
        if (roleRepository.existsByNameAndIdNot(name, id)) {
            throw new RoleNameDuplicateExceptionDomainException(name);
        }
    }

    private static Set<PermissionIdDomainValueObj> mapPermissionIds(Set<String> ids) {
        if (ids == null) {
            return new LinkedHashSet<>();
        }
        Set<PermissionIdDomainValueObj> result = new LinkedHashSet<>();
        for (String id : ids) {
            result.add(new PermissionIdDomainValueObj(id));
        }
        return result;
    }

    private RoleAppDto toResult(RoleDomainAggregate role) {
        Set<String> permissionIds = new LinkedHashSet<>();
        for (PermissionIdDomainValueObj pid : role.getPermissionIds()) {
            permissionIds.add(pid.getValue());
        }
        return new RoleAppDto(role.getId().getValue(), role.getName(), role.getStatus().name(), permissionIds,
                role.getCreatedAt(), role.getUpdatedAt(), role.getCreatedBy(), role.getUpdatedBy(), role.isBuiltIn());
    }

}
