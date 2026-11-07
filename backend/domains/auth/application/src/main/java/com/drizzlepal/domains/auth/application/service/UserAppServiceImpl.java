package com.drizzlepal.domains.auth.application.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.exception.UsernameDuplicateExceptionDomainException;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.valueobject.PasswordDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.auth.application.dto.CreateUserAppDto;
import com.drizzlepal.domains.auth.application.dto.DataScopeFilterAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateUserAppDto;
import com.drizzlepal.domains.auth.application.dto.UserAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.auth.domain.model.aggregate.UserDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatusDomainEnum;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePortDomainPort;
import com.drizzlepal.domains.auth.domain.repository.UserRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public class UserAppServiceImpl implements UserAppService, ApplicationService {

    /**
     * 用户仓储
     */
    private final UserRepositoryDomainRepository userRepository;

    /**
     * 密码编码器
     */
    private final PasswordEncoderDomainPort passwordEncoder;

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
     * 构造用户应用服务。
     *
     * @param userRepository        用户仓储
     * @param passwordEncoder       密码编码器端口
     * @param authorizationService  授权应用服务
     * @param permissionCachePort   权限缓存端口
     * @param domainLogger          领域日志端口
     */
    public UserAppServiceImpl(UserRepositoryDomainRepository userRepository, PasswordEncoderDomainPort passwordEncoder,
            AuthorizationAppService authorizationService, PermissionCachePortDomainPort permissionCachePort,
            DomainLogger domainLogger) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authorizationService = authorizationService;
        this.permissionCachePort = permissionCachePort;
        this.domainLogger = domainLogger;
    }

    @Override
    public UserAppDto create(CreateUserAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.users.create");
        if (userRepository.existsByUsername(command.getUsername())) {
            throw new UsernameDuplicateExceptionDomainException(command.getUsername());
        }
        UserIdDomainValueObj id = new UserIdDomainValueObj(command.getId());
        PasswordDomainValueObj password = PasswordDomainValueObj.fromPlainText(command.getPassword(), passwordEncoder);
        Set<RoleIdDomainValueObj> roleIds = mapRoleIds(command.getRoleIds());
        UserDomainAggregate user = new UserDomainAggregate(id, command.getUsername(), password, command.getEmail(),
                command.getMobile(), roleIds, UserStatusDomainEnum.ACTIVE);
        userRepository.save(user);
        permissionCachePort.evictUser(id.getValue());
        domainLogger.trace(System.currentTimeMillis() - start, "创建用户",
                Map.of("userId", id.getValue(), "username", command.getUsername(), "status", user.getStatus().name()));
        return toResult(user);
    }

    @Override
    public UserAppDto update(UpdateUserAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureUserScope(operatorId, command.getId(), "api.admin.users.update");
        UserIdDomainValueObj id = new UserIdDomainValueObj(command.getId());
        UserDomainAggregate existed = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundAppException("用户不存在"));
        boolean builtIn = existed.isBuiltIn();
        Set<RoleIdDomainValueObj> roleIds = mapRoleIds(command.getRoleIds());
        UserDomainAggregate user = new UserDomainAggregate(id, existed.getUsername(), existed.getPassword(),
                command.getEmail(), command.getMobile(), roleIds, existed.getStatus(), existed.getFailedLoginCount(),
                existed.getLockoutUntil());
        user.setBuiltIn(builtIn);
        userRepository.save(user);
        permissionCachePort.evictUser(id.getValue());
        domainLogger.trace(System.currentTimeMillis() - start, "更新用户",
                Map.of("userId", id.getValue(), "status", user.getStatus().name()));
        return toResult(user);
    }

    @Override
    public UserAppDto findById(String id, String operatorId) {
        authorizationService.ensureUserScope(operatorId, id, "api.admin.users.detail");
        UserIdDomainValueObj userId = new UserIdDomainValueObj(id);
        UserDomainAggregate user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundAppException("用户不存在"));
        return toResult(user);
    }

    @Override
    public PageResult<UserAppDto> page(Pageable pageable, String keyword, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.users.page");
        DataScopeFilterAppDto filter = authorizationService.resolveDataScopeFilter(operatorId, "api.admin.users.page");
        PageResult<UserDomainAggregate> userPage;
        if (filter.isSelfOnly()) {
            userPage = userRepository.findPage(pageable.getPage(), pageable.getSize(), keyword, operatorId);
        } else {
            userPage = userRepository.findPage(pageable.getPage(), pageable.getSize(), keyword);
        }
        List<UserAppDto> records = userPage.getRecords().stream()
                .filter(user -> !filter.getOwnerBlacklist().contains(user.getId().getValue())).map(this::toResult)
                .toList();
        return new PageResult<>(records, userPage.getTotal(), userPage.getPage(), userPage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        long start = System.currentTimeMillis();
        UserIdDomainValueObj userId = new UserIdDomainValueObj(id);
        authorizationService.ensureUserScope(operatorId, id, "api.admin.users.delete");
        UserDomainAggregate user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundAppException("用户不存在"));
        if (user.isBuiltIn() && !authorizationService.isResourceGranted(operatorId, "button.admin.builtin.delete")) {
            throw new BuiltInEntityProtectedExceptionDomainException("用户", id);
        }
        userRepository.deleteById(userId);
        permissionCachePort.evictUser(userId.getValue());
        domainLogger.trace(System.currentTimeMillis() - start, "删除用户", Map.of("userId", userId.getValue()));
    }

    @Override
    public UserAppDto activate(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "api.admin.users.update", "启用", UserDomainAggregate::activate);
    }

    @Override
    public UserAppDto deactivate(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "api.admin.users.update", "停用", UserDomainAggregate::deactivate);
    }

    @Override
    public UserAppDto lock(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "api.admin.users.update", "锁定", UserDomainAggregate::lock);
    }

    @Override
    public UserAppDto unlock(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "api.admin.users.update", "解锁", UserDomainAggregate::unlock);
    }

    private UserAppDto applyStatusTransition(String id, String operatorId, String resource, String action,
            java.util.function.Consumer<UserDomainAggregate> transition) {
        long start = System.currentTimeMillis();
        authorizationService.ensureUserScope(operatorId, id, resource);
        UserIdDomainValueObj userId = new UserIdDomainValueObj(id);
        UserDomainAggregate user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundAppException("用户不存在"));
        transition.accept(user);
        userRepository.save(user);
        domainLogger.trace(System.currentTimeMillis() - start, "{}用户".formatted(action),
                Map.of("userId", userId.getValue(), "status", user.getStatus().name()));
        return toResult(user);
    }

    private static Set<RoleIdDomainValueObj> mapRoleIds(Set<String> ids) {
        if (ids == null) {
            return new LinkedHashSet<>();
        }
        Set<RoleIdDomainValueObj> result = new LinkedHashSet<>();
        for (String id : ids) {
            result.add(new RoleIdDomainValueObj(id));
        }
        return result;
    }

    private UserAppDto toResult(UserDomainAggregate user) {
        Set<String> roleIds = new LinkedHashSet<>();
        for (RoleIdDomainValueObj rid : user.getRoleIds()) {
            roleIds.add(rid.getValue());
        }
        return new UserAppDto(user.getId().getValue(), user.getUsername(), user.getEmail(), user.getMobile(),
                user.getStatus().name(), roleIds, user.getCreatedAt(), user.getUpdatedAt(), user.getCreatedBy(),
                user.getUpdatedBy(), user.isBuiltIn());
    }

}
