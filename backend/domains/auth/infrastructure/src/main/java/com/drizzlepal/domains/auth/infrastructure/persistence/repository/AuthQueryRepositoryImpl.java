package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.drizzlepal.domains.auth.application.model.SessionId;
import com.drizzlepal.domains.auth.application.model.SessionStatus;
import com.drizzlepal.domains.auth.application.repository.AuthQueryRepository;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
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

    /**
     * 构造 认证查询仓储实现。
     *
     * @param userRoleMapper
     *        用户角色关系 Mapper
     * @param rolePermissionMapper
     *        角色权限关系 Mapper
     * @param permissionResourceMapper
     *        权限资源关系 Mapper
     * @param sessionMapper
     *        会话 Mapper
     */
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
        for (String roleIdValue : userRoleMapper.selectRoleIdsByUserId(userId.getValue())) {
            for (String permissionIdValue : rolePermissionMapper.selectPermissionIdsByRoleId(roleIdValue)) {
                permissionIds.add(new PermissionId(permissionIdValue));
            }
        }
        return permissionIds;
    }

    @Override
    public Set<RoleId> findRoleIdsByUserId(UserId userId) {
        Set<RoleId> roleIds = new LinkedHashSet<>();
        for (String roleIdValue : userRoleMapper.selectRoleIdsByUserId(userId.getValue())) {
            roleIds.add(new RoleId(roleIdValue));
        }
        return roleIds;
    }

    @Override
    public Set<ResourceId> findResourceIdsByUserId(UserId userId) {
        Set<ResourceId> resourceIds = new LinkedHashSet<>();
        for (PermissionId permissionId : findPermissionIdsByUserId(userId)) {
            for (String resourceIdValue : permissionResourceMapper
                    .selectResourceIdsByPermissionId(permissionId.getValue())) {
                resourceIds.add(new ResourceId(resourceIdValue));
            }
        }
        return resourceIds;
    }

    @Override
    public boolean existsActiveSession(SessionId sessionId) {
        return sessionMapper.selectCount(Wrappers.lambdaQuery(SessionDO.class)
                .eq(SessionDO::getId, sessionId.getValue()).eq(SessionDO::getStatus, SessionStatus.ACTIVE.name())
                .gt(SessionDO::getExpiresAt, LocalDateTime.now())) > 0;
    }

}
