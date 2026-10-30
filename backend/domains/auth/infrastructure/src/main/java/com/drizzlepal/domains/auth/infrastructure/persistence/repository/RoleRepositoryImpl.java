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
import com.drizzlepal.domains.auth.domain.model.aggregate.RoleDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.RoleRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.assembler.RoleAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RoleDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RolePermissionRelationDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RoleMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RolePermissionMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class RoleRepositoryImpl extends BaseMybatisPlusRepository<RoleMapper, RoleDO> implements RoleRepositoryDomainRepository {

    private final RolePermissionMapper rolePermissionMapper;
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造 角色仓储实现。
     *
     * @param roleMapper           角色 Mapper
     * @param rolePermissionMapper 角色权限关系 Mapper
     * @param tokenContextProvider 令牌上下文提供者
     */
    public RoleRepositoryImpl(RoleMapper roleMapper, RolePermissionMapper rolePermissionMapper,
            TokenContextProvider tokenContextProvider) {
        super(roleMapper);
        this.rolePermissionMapper = rolePermissionMapper;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public RoleDomainAggregate save(RoleDomainAggregate role) {
        RoleDO roleDO = RoleAssembler.toDO(role);
        saveOrUpdate(roleDO);
        rolePermissionMapper.deleteByRoleId(roleDO.getId());
        LocalDateTime now = LocalDateTime.now();
        Set<PermissionIdDomainValueObj> permissionIds = role.getPermissionIds() == null ? new LinkedHashSet<>()
                : role.getPermissionIds();
        for (PermissionIdDomainValueObj permissionId : permissionIds) {
            RolePermissionRelationDO relationDO = new RolePermissionRelationDO();
            relationDO.setRoleId(roleDO.getId());
            relationDO.setPermissionId(permissionId.getValue());
            relationDO.setCreatedAt(now);
            rolePermissionMapper.insert(relationDO);
        }
        role.setCreatedAt(roleDO.getCreatedAt());
        role.setUpdatedAt(roleDO.getUpdatedAt());
        role.setCreatedBy(roleDO.getCreatedBy());
        role.setUpdatedBy(roleDO.getUpdatedBy());
        return role;
    }

    @Override
    public Optional<RoleDomainAggregate> findById(RoleIdDomainValueObj roleId) {
        return findActiveById(roleId.getValue()).map(roleDO -> RoleAssembler.toDomain(roleDO,
                rolePermissionMapper.selectPermissionIdsByRoleId(roleDO.getId())));
    }

    @Override
    public List<RoleDomainAggregate> findAll() {
        List<RoleDO> roleDOs = mapper.selectList(new QueryWrapper<RoleDO>().eq("deleted", Boolean.FALSE));
        List<RoleDomainAggregate> roles = new ArrayList<>();
        for (RoleDO roleDO : roleDOs) {
            List<String> permissionIds = rolePermissionMapper.selectPermissionIdsByRoleId(roleDO.getId());
            roles.add(RoleAssembler.toDomain(roleDO, permissionIds));
        }
        return roles;
    }

    @Override
    public boolean existsByNameAndIdNot(String name, RoleIdDomainValueObj id) {
        LambdaQueryWrapper<RoleDO> wrapper = new LambdaQueryWrapper<RoleDO>().eq(RoleDO::getName, name)
                .eq(RoleDO::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(RoleDO::getId, id.getValue());
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(RoleIdDomainValueObj roleId) {
        findById(roleId).ifPresent(role -> {
            role.markDeleted(tokenContextProvider.getUserId().orElse(null));
            RoleDO roleDO = new RoleDO();
            roleDO.setId(role.getId().getValue());
            roleDO.setDeletedBy(role.getDeletedBy());
            roleDO.setDeletedAt(role.getDeletedAt());
            softDeleteById(roleDO);
        });
    }

    @Override
    protected void beforeCreate(RoleDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(RoleDO existed, RoleDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
        current.setBuiltIn(existed.getBuiltIn());
    }

    @Override
    public PageResult<RoleDomainAggregate> findPage(int page, int size, String keyword) {
        Page<RoleDO> mpPage = new Page<>(page, size);
        QueryWrapper<RoleDO> wrapper = new QueryWrapper<RoleDO>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        wrapper.orderByAsc("created_at");
        mpPage = mapper.selectPage(mpPage, wrapper);
        List<RoleDomainAggregate> records = new ArrayList<>();
        for (RoleDO roleDO : mpPage.getRecords()) {
            List<String> permissionIds = rolePermissionMapper.selectPermissionIdsByRoleId(roleDO.getId());
            records.add(RoleAssembler.toDomain(roleDO, permissionIds));
        }
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
