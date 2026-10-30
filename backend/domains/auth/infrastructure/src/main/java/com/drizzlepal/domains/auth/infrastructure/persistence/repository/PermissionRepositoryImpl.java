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
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.domain.model.aggregate.PermissionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.PermissionRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.assembler.PermissionAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.PermissionDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.PermissionResourceRelationDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.PermissionMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.PermissionResourceMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class PermissionRepositoryImpl extends BaseMybatisPlusRepository<PermissionMapper, PermissionDO>
        implements PermissionRepositoryDomainRepository {

    private final PermissionResourceMapper permissionResourceMapper;
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造 权限仓储实现。
     *
     * @param permissionMapper         权限 Mapper
     * @param permissionResourceMapper 权限资源关系 Mapper
     * @param tokenContextProvider     令牌上下文提供者
     */
    public PermissionRepositoryImpl(PermissionMapper permissionMapper,
            PermissionResourceMapper permissionResourceMapper, TokenContextProvider tokenContextProvider) {
        super(permissionMapper);
        this.permissionResourceMapper = permissionResourceMapper;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public PermissionDomainAggregate save(PermissionDomainAggregate permission) {
        PermissionDO permissionDO = PermissionAssembler.toDO(permission);
        saveOrUpdate(permissionDO);
        permissionResourceMapper.deleteByPermissionId(permissionDO.getId());
        LocalDateTime now = LocalDateTime.now();
        Set<ResourceIdDomainValueObj> resourceIds = permission.getResourceIds() == null ? new LinkedHashSet<>()
                : permission.getResourceIds();
        for (ResourceIdDomainValueObj resourceId : resourceIds) {
            PermissionResourceRelationDO relationDO = new PermissionResourceRelationDO();
            relationDO.setPermissionId(permissionDO.getId());
            relationDO.setResourceId(resourceId.getValue());
            relationDO.setCreatedAt(now);
            permissionResourceMapper.insert(relationDO);
        }
        permission.setCreatedAt(permissionDO.getCreatedAt());
        permission.setUpdatedAt(permissionDO.getUpdatedAt());
        permission.setCreatedBy(permissionDO.getCreatedBy());
        permission.setUpdatedBy(permissionDO.getUpdatedBy());
        return permission;
    }

    @Override
    public Optional<PermissionDomainAggregate> findById(PermissionIdDomainValueObj permissionId) {
        return findActiveById(permissionId.getValue()).map(permissionDO -> PermissionAssembler.toDomain(permissionDO,
                permissionResourceMapper.selectResourceIdsByPermissionId(permissionDO.getId())));
    }

    @Override
    public List<PermissionDomainAggregate> findAll() {
        List<PermissionDO> permissionDOs = mapper
                .selectList(new QueryWrapper<PermissionDO>().eq("deleted", Boolean.FALSE));
        List<PermissionDomainAggregate> permissions = new ArrayList<>();
        for (PermissionDO permissionDO : permissionDOs) {
            List<String> resourceIds = permissionResourceMapper.selectResourceIdsByPermissionId(permissionDO.getId());
            permissions.add(PermissionAssembler.toDomain(permissionDO, resourceIds));
        }
        return permissions;
    }

    @Override
    public boolean existsByNameAndIdNot(String name, PermissionIdDomainValueObj id) {
        LambdaQueryWrapper<PermissionDO> wrapper = new LambdaQueryWrapper<PermissionDO>()
                .eq(PermissionDO::getName, name).eq(PermissionDO::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(PermissionDO::getId, id.getValue());
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(PermissionIdDomainValueObj permissionId) {
        findById(permissionId).ifPresent(permission -> {
            permission.markDeleted(tokenContextProvider.getUserId().orElse(null));
            PermissionDO permissionDO = new PermissionDO();
            permissionDO.setId(permission.getId().getValue());
            permissionDO.setDeletedBy(permission.getDeletedBy());
            permissionDO.setDeletedAt(permission.getDeletedAt());
            softDeleteById(permissionDO);
        });
    }

    @Override
    protected void beforeCreate(PermissionDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(PermissionDO existed, PermissionDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
        current.setBuiltIn(existed.getBuiltIn());
    }

    @Override
    public PageResult<PermissionDomainAggregate> findPage(int page, int size, String keyword) {
        Page<PermissionDO> mpPage = new Page<>(page, size);
        QueryWrapper<PermissionDO> wrapper = new QueryWrapper<PermissionDO>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        wrapper.orderByAsc("created_at");
        mpPage = mapper.selectPage(mpPage, wrapper);
        List<PermissionDomainAggregate> records = new ArrayList<>();
        for (PermissionDO permissionDO : mpPage.getRecords()) {
            List<String> resourceIds = permissionResourceMapper.selectResourceIdsByPermissionId(permissionDO.getId());
            records.add(PermissionAssembler.toDomain(permissionDO, resourceIds));
        }
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
