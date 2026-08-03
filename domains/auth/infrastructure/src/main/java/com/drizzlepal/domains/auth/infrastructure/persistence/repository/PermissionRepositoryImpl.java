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
import com.drizzlepal.domains.auth.domain.model.aggregate.Permission;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.repository.PermissionRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.PermissionAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.PermissionDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.PermissionResourceRelationDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.PermissionMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.PermissionResourceMapper;

@Repository
public class PermissionRepositoryImpl implements PermissionRepository {

    private final PermissionMapper permissionMapper;

    private final PermissionResourceMapper permissionResourceMapper;

    public PermissionRepositoryImpl(PermissionMapper permissionMapper,
            PermissionResourceMapper permissionResourceMapper) {
        this.permissionMapper = permissionMapper;
        this.permissionResourceMapper = permissionResourceMapper;
    }

    @Override
    public Permission save(Permission permission) {
        PermissionDO permissionDO = PermissionAssembler.toDO(permission);
        PermissionDO existed = permissionMapper.selectById(permissionDO.getId());
        LocalDateTime now = LocalDateTime.now();
        if (existed == null) {
            permissionDO.setCreatedAt(now);
            permissionDO.setUpdatedAt(now);
            permissionDO.setDeleted(Boolean.FALSE);
            permissionMapper.insert(permissionDO);
        } else {
            permissionDO.setCreatedAt(existed.getCreatedAt());
            permissionDO.setUpdatedAt(now);
            permissionDO.setDeleted(existed.getDeleted());
            permissionMapper.updateById(permissionDO);
        }
        permissionResourceMapper.deleteByPermissionId(permissionDO.getId());
        Set<ResourceId> resourceIds = permission.getResourceIds() == null
                ? new LinkedHashSet<>()
                : permission.getResourceIds();
        for (ResourceId resourceId : resourceIds) {
            PermissionResourceRelationDO relationDO = new PermissionResourceRelationDO();
            relationDO.setPermissionId(permissionDO.getId());
            relationDO.setResourceId(resourceId.getValue());
            relationDO.setCreatedAt(now);
            permissionResourceMapper.insert(relationDO);
        }
        return permission;
    }

    @Override
    public Optional<Permission> findById(PermissionId permissionId) {
        PermissionDO permissionDO = permissionMapper.selectById(permissionId.getValue());
        if (permissionDO == null || Boolean.TRUE.equals(permissionDO.getDeleted())) {
            return Optional.empty();
        }
        List<String> resourceIds = permissionResourceMapper.selectResourceIdsByPermissionId(permissionDO.getId());
        return Optional.of(PermissionAssembler.toDomain(permissionDO, resourceIds));
    }

    @Override
    public List<Permission> findAll() {
        List<PermissionDO> permissionDOs = permissionMapper
                .selectList(new QueryWrapper<PermissionDO>().eq("deleted", Boolean.FALSE));
        List<Permission> permissions = new ArrayList<>();
        for (PermissionDO permissionDO : permissionDOs) {
            List<String> resourceIds = permissionResourceMapper.selectResourceIdsByPermissionId(permissionDO.getId());
            permissions.add(PermissionAssembler.toDomain(permissionDO, resourceIds));
        }
        return permissions;
    }

    @Override
    public boolean existsByNameAndIdNot(String name, PermissionId id) {
        LambdaQueryWrapper<PermissionDO> wrapper = new LambdaQueryWrapper<PermissionDO>()
                .eq(PermissionDO::getName, name).eq(PermissionDO::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(PermissionDO::getId, id.getValue());
        }
        return permissionMapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(PermissionId permissionId) {
        PermissionDO permissionDO = new PermissionDO();
        permissionDO.setId(permissionId.getValue());
        permissionDO.setDeleted(Boolean.TRUE);
        permissionDO.setUpdatedAt(LocalDateTime.now());
        permissionMapper.updateById(permissionDO);
    }

}
