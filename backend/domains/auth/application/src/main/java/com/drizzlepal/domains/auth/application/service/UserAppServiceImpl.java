package com.drizzlepal.domains.auth.application.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.exception.UsernameDuplicateException;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedException;
import com.drizzlepal.domains.auth.domain.model.valueobject.Password;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.auth.application.dto.CreateUserAppDto;
import com.drizzlepal.domains.auth.application.dto.DataScopeFilterAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateUserAppDto;
import com.drizzlepal.domains.auth.application.dto.UserAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatus;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePort;
import com.drizzlepal.domains.auth.domain.repository.UserRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public class UserAppServiceImpl implements UserAppService, ApplicationService {

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    private final AuthorizationAppService authorizationService;

    private final PermissionCachePort permissionCachePort;

    private final DomainLogger domainLogger;

    public UserAppServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder,
            AuthorizationAppService authorizationService, PermissionCachePort permissionCachePort,
            DomainLogger domainLogger) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authorizationService = authorizationService;
        this.permissionCachePort = permissionCachePort;
        this.domainLogger = domainLogger;
    }

    @Override
    public UserAppDto create(CreateUserAppDto command, String operatorId) {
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
    public UserAppDto update(UpdateUserAppDto command, String operatorId) {
        authorizationService.ensureUserScope(operatorId, command.getId(), "api.admin.users.update");
        UserId id = new UserId(command.getId());
        User existed = userRepository.findById(id).orElseThrow(() -> new EntityNotFoundAppException("用户不存在"));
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
    public UserAppDto findById(String id, String operatorId) {
        authorizationService.ensureUserScope(operatorId, id, "api.admin.users.detail");
        UserId userId = new UserId(id);
        User user = userRepository.findById(userId).orElseThrow(() -> new EntityNotFoundAppException("用户不存在"));
        return toResult(user);
    }

    @Override
    public PageResult<UserAppDto> page(Pageable pageable, String keyword, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.users.page");
        DataScopeFilterAppDto filter = authorizationService.resolveDataScopeFilter(operatorId, "api.admin.users.page");
        PageResult<User> userPage;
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
        UserId userId = new UserId(id);
        authorizationService.ensureUserScope(operatorId, id, "api.admin.users.delete");
        User user = userRepository.findById(userId).orElseThrow(() -> new EntityNotFoundAppException("用户不存在"));
        if (user.isBuiltIn() && !authorizationService.isResourceGranted(operatorId, "button.admin.builtin.delete")) {
            throw new BuiltInEntityProtectedException("用户", id);
        }
        userRepository.deleteById(userId);
        permissionCachePort.evictUser(userId.getValue());
        domainLogger.operation("删除用户 userId={}", userId.getValue());
    }

    @Override
    public UserAppDto activate(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "api.admin.users.update", "启用", User::activate);
    }

    @Override
    public UserAppDto deactivate(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "api.admin.users.update", "停用", User::deactivate);
    }

    @Override
    public UserAppDto lock(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "api.admin.users.update", "锁定", User::lock);
    }

    @Override
    public UserAppDto unlock(String id, String operatorId) {
        return applyStatusTransition(id, operatorId, "api.admin.users.update", "解锁", User::unlock);
    }

    private UserAppDto applyStatusTransition(String id, String operatorId, String resource, String action,
            java.util.function.Consumer<User> transition) {
        authorizationService.ensureUserScope(operatorId, id, resource);
        UserId userId = new UserId(id);
        User user = userRepository.findById(userId).orElseThrow(() -> new EntityNotFoundAppException("用户不存在"));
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

    private UserAppDto toResult(User user) {
        Set<String> roleIds = new LinkedHashSet<>();
        for (RoleId rid : user.getRoleIds()) {
            roleIds.add(rid.getValue());
        }
        return new UserAppDto(user.getId().getValue(), user.getUsername(), user.getEmail(), user.getMobile(),
                user.getStatus().name(), roleIds, user.getCreatedAt(), user.getUpdatedAt(), user.getCreatedBy(),
                user.getUpdatedBy(), user.isBuiltIn());
    }

}
