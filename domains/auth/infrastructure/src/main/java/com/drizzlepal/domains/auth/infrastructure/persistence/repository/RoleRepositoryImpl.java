package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.aggregate.Role;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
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
        Set<PermissionId> permissionIds = role.getPermissionIds() == null
                ? new LinkedHashSet<>()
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

    @Override
    public List<Role> findAll() {
        List<RoleDO> roleDOs = roleMapper.selectList(new QueryWrapper<RoleDO>().eq("deleted", Boolean.FALSE));
        List<Role> roles = new ArrayList<>();
        for (RoleDO roleDO : roleDOs) {
            List<String> permissionIds = rolePermissionMapper.selectPermissionIdsByRoleId(roleDO.getId());
            roles.add(RoleAssembler.toDomain(roleDO, permissionIds));
        }
        return roles;
    }

    @Override
    public boolean existsByNameAndIdNot(String name, RoleId id) {
        LambdaQueryWrapper<RoleDO> wrapper = new LambdaQueryWrapper<RoleDO>().eq(RoleDO::getName, name)
                .eq(RoleDO::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(RoleDO::getId, id.getValue());
        }
        return roleMapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(RoleId roleId) {
        RoleDO roleDO = new RoleDO();
        roleDO.setId(roleId.getValue());
        roleDO.setDeleted(Boolean.TRUE);
        roleDO.setUpdatedAt(LocalDateTime.now());
        roleMapper.updateById(roleDO);
    }

}
