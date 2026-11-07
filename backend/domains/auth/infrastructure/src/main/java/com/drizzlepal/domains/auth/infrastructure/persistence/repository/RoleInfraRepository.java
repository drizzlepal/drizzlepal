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
import com.drizzlepal.domains.auth.domain.model.aggregate.RoleDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.RoleRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.assembler.RoleInfraAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RoleInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RolePermissionRelationInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RoleInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RolePermissionInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class RoleInfraRepository extends BaseMybatisPlusRepository<RoleInfraMapper, RoleInfraDataObj>
        implements RoleRepositoryDomainRepository, InfrastructureRepository {

    /** 角色权限关系 Mapper。 */
    private final RolePermissionInfraMapper rolePermissionMapper;

    /** 令牌上下文提供者（用于审计操作人）。 */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造 角色仓储实现。
     *
     * @param roleMapper           角色 Mapper
     * @param rolePermissionMapper 角色权限关系 Mapper
     * @param tokenContextProvider 令牌上下文提供者
     */
    public RoleInfraRepository(RoleInfraMapper roleMapper, RolePermissionInfraMapper rolePermissionMapper,
            TokenContextProvider tokenContextProvider) {
        super(roleMapper);
        this.rolePermissionMapper = rolePermissionMapper;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public RoleDomainAggregate save(RoleDomainAggregate role) {
        RoleInfraDataObj roleDO = RoleInfraAssembler.toDO(role);
        saveOrUpdate(roleDO);
        rolePermissionMapper.deleteByRoleId(roleDO.getId());
        LocalDateTime now = LocalDateTime.now();
        Set<PermissionIdDomainValueObj> permissionIds = role.getPermissionIds() == null ? new LinkedHashSet<>()
                : role.getPermissionIds();
        for (PermissionIdDomainValueObj permissionId : permissionIds) {
            RolePermissionRelationInfraDataObj relationDO = new RolePermissionRelationInfraDataObj();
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
        return findActiveById(roleId.getValue()).map(roleDO -> RoleInfraAssembler.toDomain(roleDO,
                rolePermissionMapper.selectPermissionIdsByRoleId(roleDO.getId())));
    }

    @Override
    public List<RoleDomainAggregate> findAll() {
        List<RoleInfraDataObj> roleDOs = mapper
                .selectList(new QueryWrapper<RoleInfraDataObj>().eq("deleted", Boolean.FALSE));
        List<RoleDomainAggregate> roles = new ArrayList<>();
        for (RoleInfraDataObj roleDO : roleDOs) {
            List<String> permissionIds = rolePermissionMapper.selectPermissionIdsByRoleId(roleDO.getId());
            roles.add(RoleInfraAssembler.toDomain(roleDO, permissionIds));
        }
        return roles;
    }

    @Override
    public boolean existsByNameAndIdNot(String name, RoleIdDomainValueObj id) {
        LambdaQueryWrapper<RoleInfraDataObj> wrapper = new LambdaQueryWrapper<RoleInfraDataObj>()
                .eq(RoleInfraDataObj::getName, name).eq(RoleInfraDataObj::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(RoleInfraDataObj::getId, id.getValue());
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(RoleIdDomainValueObj roleId) {
        findById(roleId).ifPresent(role -> {
            role.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            RoleInfraDataObj roleDO = new RoleInfraDataObj();
            roleDO.setId(role.getId().getValue());
            roleDO.setDeletedBy(role.getDeletedBy());
            roleDO.setDeletedAt(role.getDeletedAt());
            softDeleteById(roleDO);
        });
    }

    @Override
    protected void beforeCreate(RoleInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(RoleInfraDataObj existed, RoleInfraDataObj current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
        current.setBuiltIn(existed.getBuiltIn());
    }

    @Override
    public PageResult<RoleDomainAggregate> findPage(int page, int size, String keyword) {
        Page<RoleInfraDataObj> mpPage = new Page<>(page, size);
        QueryWrapper<RoleInfraDataObj> wrapper = new QueryWrapper<RoleInfraDataObj>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        wrapper.orderByAsc("created_at");
        mpPage = mapper.selectPage(mpPage, wrapper);
        List<RoleDomainAggregate> records = new ArrayList<>();
        for (RoleInfraDataObj roleDO : mpPage.getRecords()) {
            List<String> permissionIds = rolePermissionMapper.selectPermissionIdsByRoleId(roleDO.getId());
            records.add(RoleInfraAssembler.toDomain(roleDO, permissionIds));
        }
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
