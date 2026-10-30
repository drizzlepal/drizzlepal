package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionStatusDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SessionDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.PermissionResourceMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RolePermissionMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SessionMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserRoleMapper;

@Repository
public class AuthQueryRepositoryImpl implements AuthQueryRepositoryDomainRepository {

    private final UserRoleMapper userRoleMapper;

    private final RolePermissionMapper rolePermissionMapper;

    private final PermissionResourceMapper permissionResourceMapper;

    private final SessionMapper sessionMapper;

    /**
     * 构造 认证查询仓储实现。
     *
     * @param userRoleMapper           用户角色关系 Mapper
     * @param rolePermissionMapper     角色权限关系 Mapper
     * @param permissionResourceMapper 权限资源关系 Mapper
     * @param sessionMapper            会话 Mapper
     */
    public AuthQueryRepositoryImpl(UserRoleMapper userRoleMapper, RolePermissionMapper rolePermissionMapper,
            PermissionResourceMapper permissionResourceMapper, SessionMapper sessionMapper) {
        this.userRoleMapper = userRoleMapper;
        this.rolePermissionMapper = rolePermissionMapper;
        this.permissionResourceMapper = permissionResourceMapper;
        this.sessionMapper = sessionMapper;
    }

    @Override
    public Set<PermissionIdDomainValueObj> findPermissionIdsByUserId(UserIdDomainValueObj userId) {
        Set<PermissionIdDomainValueObj> permissionIds = new LinkedHashSet<>();
        for (String roleIdValue : userRoleMapper.selectRoleIdsByUserId(userId.getValue())) {
            for (String permissionIdValue : rolePermissionMapper.selectPermissionIdsByRoleId(roleIdValue)) {
                permissionIds.add(new PermissionIdDomainValueObj(permissionIdValue));
            }
        }
        return permissionIds;
    }

    @Override
    public Set<RoleIdDomainValueObj> findRoleIdsByUserId(UserIdDomainValueObj userId) {
        Set<RoleIdDomainValueObj> roleIds = new LinkedHashSet<>();
        for (String roleIdValue : userRoleMapper.selectRoleIdsByUserId(userId.getValue())) {
            roleIds.add(new RoleIdDomainValueObj(roleIdValue));
        }
        return roleIds;
    }

    @Override
    public Set<ResourceIdDomainValueObj> findResourceIdsByUserId(UserIdDomainValueObj userId) {
        Set<ResourceIdDomainValueObj> resourceIds = new LinkedHashSet<>();
        for (PermissionIdDomainValueObj permissionId : findPermissionIdsByUserId(userId)) {
            for (String resourceIdValue : permissionResourceMapper
                    .selectResourceIdsByPermissionId(permissionId.getValue())) {
                resourceIds.add(new ResourceIdDomainValueObj(resourceIdValue));
            }
        }
        return resourceIds;
    }

    @Override
    public boolean existsActiveSession(SessionIdDomainValueObj sessionId) {
        return sessionMapper.selectCount(Wrappers.lambdaQuery(SessionDO.class)
                .eq(SessionDO::getId, sessionId.getValue()).eq(SessionDO::getStatus, SessionStatusDomainValueObj.ACTIVE.name())
                .gt(SessionDO::getExpiresAt, LocalDateTime.now())) > 0;
    }

}
