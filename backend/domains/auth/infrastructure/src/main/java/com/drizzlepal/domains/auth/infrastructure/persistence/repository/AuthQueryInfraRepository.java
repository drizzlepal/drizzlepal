package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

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
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SessionInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.PermissionResourceInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RolePermissionInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SessionInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.UserRoleInfraMapper;

@Repository
public class AuthQueryInfraRepository implements AuthQueryRepositoryDomainRepository, InfrastructureRepository {

    /** 用户角色关系 Mapper。 */
    private final UserRoleInfraMapper userRoleMapper;

    /** 角色权限关系 Mapper。 */
    private final RolePermissionInfraMapper rolePermissionMapper;

    /** 权限资源关系 Mapper。 */
    private final PermissionResourceInfraMapper permissionResourceMapper;

    /** 会话 Mapper。 */
    private final SessionInfraMapper sessionMapper;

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
    public AuthQueryInfraRepository(UserRoleInfraMapper userRoleMapper, RolePermissionInfraMapper rolePermissionMapper,
            PermissionResourceInfraMapper permissionResourceMapper, SessionInfraMapper sessionMapper) {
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
        return sessionMapper.selectCount(
                Wrappers.lambdaQuery(SessionInfraDataObj.class).eq(SessionInfraDataObj::getId, sessionId.getValue())
                        .eq(SessionInfraDataObj::getStatus, SessionStatusDomainValueObj.ACTIVE.name())
                        .gt(SessionInfraDataObj::getExpiresAt, LocalDateTime.now())) > 0;
    }

}
