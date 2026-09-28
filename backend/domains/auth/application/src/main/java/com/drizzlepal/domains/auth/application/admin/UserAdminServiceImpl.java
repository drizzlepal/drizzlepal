package com.drizzlepal.domains.auth.application.admin;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.domain.exception.UsernameDuplicateException;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedException;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeType;
import com.drizzlepal.domains.auth.domain.model.valueobject.Password;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.application.admin.command.CreateUserCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateUserCommand;
import com.drizzlepal.domains.auth.application.admin.result.UserResult;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundException;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.auth.application.query.UserQuery;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatus;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePort;
import com.drizzlepal.domains.auth.domain.repository.UserRepository;

public class UserAdminServiceImpl extends AbstractApplicationService implements UserAdminService {

    private final UserRepository userRepository;

    private final UserQuery userQuery;

    private final PasswordEncoder passwordEncoder;

    private final AuthorizationService authorizationService;

    private final PermissionCachePort permissionCachePort;

    private final DomainLogger domainLogger;

    /**
     * 构造用户管理服务。
     *
     * @param userRepository
     *        用户仓储
     * @param userQuery
     *        用户查询
     * @param passwordEncoder
     *        密码编码器
     * @param authorizationService
     *        授权服务
     * @param permissionCachePort
     *        权限缓存失效端口
     * @param domainLogger
     *        领域日志
     */
    public UserAdminServiceImpl(UserRepository userRepository, UserQuery userQuery, PasswordEncoder passwordEncoder,
            AuthorizationService authorizationService, PermissionCachePort permissionCachePort,
            DomainLogger domainLogger) {
        this.userRepository = userRepository;
        this.userQuery = userQuery;
        this.passwordEncoder = passwordEncoder;
        this.authorizationService = authorizationService;
        this.permissionCachePort = permissionCachePort;
        this.domainLogger = domainLogger;
    }

    @Override
    public UserResult create(CreateUserCommand command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.users.create");
        if (userRepository.existsByUsername(command.getUsername())) {
            throw new UsernameDuplicateException(command.getUsername());
        }
        UserId id = new UserId(command.getId());
        Password password = Password.fromPlainText(command.getPassword(), passwordEncoder);
        Set<RoleId> roleIds = mapRoleIds(command.getRoleIds());
        User user = new User(id, command.getUsername(), password, command.getEmail(), command.getMobile(), roleIds,
                UserStatus.ACTIVE);
        userRepository.save(user);
        permissionCachePort.evictUser(id.getValue());
        domainLogger.operation("创建用户 userId={} username={} status={}", id.getValue(), command.getUsername(),
                user.getStatus().name());
        return toResult(user);
    }

    @Override
    public UserResult update(UpdateUserCommand command, String operatorId) {
        authorizationService.ensureUserScope(operatorId, command.getId(), "api.admin.users.update");
        UserId id = new UserId(command.getId());
        User existed = userRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("用户不存在"));
        boolean builtIn = existed.isBuiltIn();
        Set<RoleId> roleIds = mapRoleIds(command.getRoleIds());
        User user = new User(id, existed.getUsername(), existed.getPassword(), command.getEmail(), command.getMobile(),
                roleIds, existed.getStatus(), existed.getFailedLoginCount(), existed.getLockoutUntil());
        user.setBuiltIn(builtIn);
        userRepository.save(user);
        permissionCachePort.evictUser(id.getValue());
        domainLogger.operation("更新用户 userId={} status={}", id.getValue(), user.getStatus().name());
        return toResult(user);
    }

    @Override
    public UserResult findById(String id, String operatorId) {
        authorizationService.ensureUserScope(operatorId, id, "api.admin.users.detail");
        UserId userId = new UserId(id);
        User user = userRepository.findById(userId).orElseThrow(() -> new EntityNotFoundException("用户不存在"));
        return toResult(user);
    }

    @Override
    public PageResult<UserResult> page(Pageable pageable, String keyword, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.users.page");
        DataScopeType scopeType = authorizationService.resolveDataScope(operatorId, "api.admin.users.page");
        if (scopeType == DataScopeType.SELF) {
            PageResult<User> userPage = userQuery.findPage(pageable.getPage(), pageable.getSize(), keyword, operatorId);
            List<UserResult> records = userPage.getRecords().stream().map(this::toResult).toList();
            return new PageResult<>(records, userPage.getTotal(), userPage.getPage(), userPage.getSize());
        }
        PageResult<User> userPage = userQuery.findPage(pageable.getPage(), pageable.getSize(), keyword);
        List<UserResult> records = userPage.getRecords().stream().map(this::toResult).toList();
        return new PageResult<>(records, userPage.getTotal(), userPage.getPage(), userPage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        UserId userId = new UserId(id);
        authorizationService.ensureUserScope(operatorId, id, "api.admin.users.delete");
        User user = userRepository.findById(userId).orElseThrow(() -> new EntityNotFoundException("用户不存在"));
        if (user.isBuiltIn() && !authorizationService.isResourceGranted(operatorId, "button.admin.builtin.delete")) {
            throw new BuiltInEntityProtectedException("用户", id);
        }
        userRepository.deleteById(userId);
        permissionCachePort.evictUser(userId.getValue());
        domainLogger.operation("删除用户 userId={}", userId.getValue());
    }

    @Override
    public UserResult activate(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "api.admin.users.update", "启用", User::activate);
    }

    @Override
    public UserResult deactivate(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "api.admin.users.update", "停用", User::deactivate);
    }

    @Override
    public UserResult lock(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "api.admin.users.update", "锁定", User::lock);
    }

    @Override
    public UserResult unlock(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "api.admin.users.update", "解锁", User::unlock);
    }

    private UserResult applyStatusTransition(String id, String operatorId, String resource, String action,
            java.util.function.Consumer<User> transition) {
        authorizationService.ensureUserScope(operatorId, id, resource);
        UserId userId = new UserId(id);
        User user = userRepository.findById(userId).orElseThrow(() -> new EntityNotFoundException("用户不存在"));
        transition.accept(user);
        userRepository.save(user);
        domainLogger.operation("{}用户 userId={} status={}", action, userId.getValue(), user.getStatus().name());
        return toResult(user);
    }

    private static Set<RoleId> mapRoleIds(Set<String> ids) {
        if (ids == null) {
            return new LinkedHashSet<>();
        }
        Set<RoleId> result = new LinkedHashSet<>();
        for (String id : ids) {
            result.add(new RoleId(id));
        }
        return result;
    }

    private UserResult toResult(User user) {
        Set<String> roleIds = new LinkedHashSet<>();
        for (RoleId rid : user.getRoleIds()) {
            roleIds.add(rid.getValue());
        }
        return new UserResult(user.getId().getValue(), user.getUsername(), user.getEmail(), user.getMobile(),
                user.getStatus().name(), roleIds, user.getCreatedAt(), user.getUpdatedAt(), user.getCreatedBy(),
                user.getUpdatedBy(), user.isBuiltIn());
    }

}
