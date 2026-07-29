package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.drizzlepal.domains.auth.domain.model.PermissionId;
import com.drizzlepal.domains.auth.domain.model.ResourceId;
import com.drizzlepal.domains.auth.domain.model.SessionId;
import com.drizzlepal.domains.auth.domain.model.SessionStatus;
import com.drizzlepal.domains.auth.domain.model.UserId;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SessionDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.PermissionResourceMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RolePermissionMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SessionMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserRoleMapper;

@Repository
public class AuthQueryRepositoryImpl implements AuthQueryRepository {

    private final UserRoleMapper userRoleMapper;

    private final RolePermissionMapper rolePermissionMapper;

    private final PermissionResourceMapper permissionResourceMapper;

    private final SessionMapper sessionMapper;

    public AuthQueryRepositoryImpl(UserRoleMapper userRoleMapper, RolePermissionMapper rolePermissionMapper,
            PermissionResourceMapper permissionResourceMapper, SessionMapper sessionMapper) {
        this.userRoleMapper = userRoleMapper;
        this.rolePermissionMapper = rolePermissionMapper;
        this.permissionResourceMapper = permissionResourceMapper;
        this.sessionMapper = sessionMapper;
    }

    @Override
    public Set<PermissionId> findPermissionIdsByUserId(UserId userId) {
        Set<PermissionId> permissionIds = new LinkedHashSet<>();
        for (String roleId : userRoleMapper.selectRoleIdsByUserId(userId.getValue())) {
            for (String permissionId : rolePermissionMapper.selectPermissionIdsByRoleId(roleId)) {
                permissionIds.add(new PermissionId(permissionId));
            }
        }
        return permissionIds;
    }

    @Override
    public Set<ResourceId> findResourceIdsByUserId(UserId userId) {
        Set<ResourceId> resourceIds = new LinkedHashSet<>();
        for (PermissionId permissionId : findPermissionIdsByUserId(userId)) {
            for (String resourceId
                    : permissionResourceMapper.selectResourceIdsByPermissionId(permissionId.getValue())) {
                resourceIds.add(new ResourceId(resourceId));
            }
        }
        return resourceIds;
    }

    @Override
    public boolean existsActiveSession(SessionId sessionId) {
        SessionDO sessionDO = sessionMapper.selectOne(new LambdaQueryWrapper<SessionDO>()
                .eq(SessionDO::getId, sessionId.getValue()).eq(SessionDO::getStatus, SessionStatus.ACTIVE.name())
                .gt(SessionDO::getExpiresAt, LocalDateTime.now()));
        return sessionDO != null;
    }

}
