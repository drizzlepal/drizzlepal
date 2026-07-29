package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Repository;

import com.drizzlepal.domains.auth.domain.model.PermissionId;
import com.drizzlepal.domains.auth.domain.model.Role;
import com.drizzlepal.domains.auth.domain.model.RoleId;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.RoleAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RoleDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RolePermissionRelationDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RoleMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RolePermissionMapper;
import com.drizzlepal.domains.auth.domain.repository.RoleRepository;

@Repository
public class RoleRepositoryImpl implements RoleRepository {

    private final RoleMapper roleMapper;

    private final RolePermissionMapper rolePermissionMapper;

    public RoleRepositoryImpl(RoleMapper roleMapper, RolePermissionMapper rolePermissionMapper) {
        this.roleMapper = roleMapper;
        this.rolePermissionMapper = rolePermissionMapper;
    }

    @Override
    public Role save(Role role) {
        RoleDO roleDO = RoleAssembler.toDO(role);
        RoleDO existed = roleMapper.selectById(roleDO.getId());
        LocalDateTime now = LocalDateTime.now();
        if (existed == null) {
            roleDO.setCreatedAt(now);
            roleDO.setUpdatedAt(now);
            roleDO.setDeleted(Boolean.FALSE);
            roleMapper.insert(roleDO);
        } else {
            roleDO.setCreatedAt(existed.getCreatedAt());
            roleDO.setUpdatedAt(now);
            roleDO.setDeleted(existed.getDeleted());
            roleMapper.updateById(roleDO);
        }
        rolePermissionMapper.deleteByRoleId(roleDO.getId());
        Set<PermissionId> permissionIds = role.getPermissionIds() == null ? new LinkedHashSet<>()
                : role.getPermissionIds();
        for (PermissionId permissionId : permissionIds) {
            RolePermissionRelationDO relationDO = new RolePermissionRelationDO();
            relationDO.setRoleId(roleDO.getId());
            relationDO.setPermissionId(permissionId.getValue());
            relationDO.setCreatedAt(now);
            rolePermissionMapper.insert(relationDO);
        }
        return role;
    }

    @Override
    public Optional<Role> findById(RoleId roleId) {
        RoleDO roleDO = roleMapper.selectById(roleId.getValue());
        if (roleDO == null || Boolean.TRUE.equals(roleDO.getDeleted())) {
            return Optional.empty();
        }
        List<String> permissionIds = rolePermissionMapper.selectPermissionIdsByRoleId(roleDO.getId());
        return Optional.of(RoleAssembler.toDomain(roleDO, permissionIds));
    }

}
