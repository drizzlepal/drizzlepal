package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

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
import com.drizzlepal.domains.auth.infrastructure.assembler.PermissionInfraAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.PermissionInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.PermissionResourceRelationInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.PermissionInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.PermissionResourceInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class PermissionInfraRepository extends BaseMybatisPlusRepository<PermissionInfraMapper, PermissionInfraDataObj>
        implements PermissionRepositoryDomainRepository, InfrastructureRepository {

    /** 权限资源关系 Mapper。 */
    private final PermissionResourceInfraMapper permissionResourceMapper;

    /** 令牌上下文提供者（用于审计操作人）。 */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造 权限仓储实现。
     *
     * @param permissionMapper         权限 Mapper
     * @param permissionResourceMapper 权限资源关系 Mapper
     * @param tokenContextProvider     令牌上下文提供者
     */
    public PermissionInfraRepository(PermissionInfraMapper permissionMapper,
            PermissionResourceInfraMapper permissionResourceMapper, TokenContextProvider tokenContextProvider) {
        super(permissionMapper);
        this.permissionResourceMapper = permissionResourceMapper;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public PermissionDomainAggregate save(PermissionDomainAggregate permission) {
        PermissionInfraDataObj permissionDO = PermissionInfraAssembler.toDO(permission);
        saveOrUpdate(permissionDO);
        permissionResourceMapper.deleteByPermissionId(permissionDO.getId());
        LocalDateTime now = LocalDateTime.now();
        Set<ResourceIdDomainValueObj> resourceIds = permission.getResourceIds() == null ? new LinkedHashSet<>()
                : permission.getResourceIds();
        for (ResourceIdDomainValueObj resourceId : resourceIds) {
            PermissionResourceRelationInfraDataObj relationDO = new PermissionResourceRelationInfraDataObj();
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
        return findActiveById(permissionId.getValue())
                .map(permissionDO -> PermissionInfraAssembler.toDomain(permissionDO,
                        permissionResourceMapper.selectResourceIdsByPermissionId(permissionDO.getId())));
    }

    @Override
    public List<PermissionDomainAggregate> findAll() {
        List<PermissionInfraDataObj> permissionDOs = mapper
                .selectList(new QueryWrapper<PermissionInfraDataObj>().eq("deleted", Boolean.FALSE));
        List<PermissionDomainAggregate> permissions = new ArrayList<>();
        for (PermissionInfraDataObj permissionDO : permissionDOs) {
            List<String> resourceIds = permissionResourceMapper.selectResourceIdsByPermissionId(permissionDO.getId());
            permissions.add(PermissionInfraAssembler.toDomain(permissionDO, resourceIds));
        }
        return permissions;
    }

    @Override
    public boolean existsByNameAndIdNot(String name, PermissionIdDomainValueObj id) {
        LambdaQueryWrapper<PermissionInfraDataObj> wrapper = new LambdaQueryWrapper<PermissionInfraDataObj>()
                .eq(PermissionInfraDataObj::getName, name).eq(PermissionInfraDataObj::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(PermissionInfraDataObj::getId, id.getValue());
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(PermissionIdDomainValueObj permissionId) {
        findById(permissionId).ifPresent(permission -> {
            permission.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            PermissionInfraDataObj permissionDO = new PermissionInfraDataObj();
            permissionDO.setId(permission.getId().getValue());
            permissionDO.setDeletedBy(permission.getDeletedBy());
            permissionDO.setDeletedAt(permission.getDeletedAt());
            softDeleteById(permissionDO);
        });
    }

    @Override
    protected void beforeCreate(PermissionInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(PermissionInfraDataObj existed, PermissionInfraDataObj current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
        current.setBuiltIn(existed.getBuiltIn());
    }

    @Override
    public PageResult<PermissionDomainAggregate> findPage(int page, int size, String keyword) {
        Page<PermissionInfraDataObj> mpPage = new Page<>(page, size);
        QueryWrapper<PermissionInfraDataObj> wrapper = new QueryWrapper<PermissionInfraDataObj>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        wrapper.orderByAsc("created_at");
        mpPage = mapper.selectPage(mpPage, wrapper);
        List<PermissionDomainAggregate> records = new ArrayList<>();
        for (PermissionInfraDataObj permissionDO : mpPage.getRecords()) {
            List<String> resourceIds = permissionResourceMapper.selectResourceIdsByPermissionId(permissionDO.getId());
            records.add(PermissionInfraAssembler.toDomain(permissionDO, resourceIds));
        }
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
