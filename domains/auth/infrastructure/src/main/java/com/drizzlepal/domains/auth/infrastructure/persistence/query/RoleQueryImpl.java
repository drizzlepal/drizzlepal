package com.drizzlepal.domains.auth.infrastructure.persistence.query;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.auth.application.model.DomainApplicationPage;
import com.drizzlepal.domains.auth.application.query.RoleQuery;
import com.drizzlepal.domains.auth.domain.model.aggregate.Role;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.RoleAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RoleDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RoleMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RolePermissionMapper;

@Component
public class RoleQueryImpl implements RoleQuery {

    private final RoleMapper roleMapper;

    private final RolePermissionMapper rolePermissionMapper;

    public RoleQueryImpl(RoleMapper roleMapper, RolePermissionMapper rolePermissionMapper) {
        this.roleMapper = roleMapper;
        this.rolePermissionMapper = rolePermissionMapper;
    }

    @Override
    public DomainApplicationPage<Role> findPage(int page, int size, String keyword) {
        Page<RoleDO> mpPage = new Page<>(page, size);
        QueryWrapper<RoleDO> wrapper = new QueryWrapper<RoleDO>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        wrapper.orderByAsc("created_at");
        mpPage = roleMapper.selectPage(mpPage, wrapper);
        List<Role> records = new ArrayList<>();
        for (RoleDO roleDO : mpPage.getRecords()) {
            List<String> permissionIds = rolePermissionMapper.selectPermissionIdsByRoleId(roleDO.getId());
            records.add(RoleAssembler.toDomain(roleDO, permissionIds));
        }
        return new DomainApplicationPage<>(records, mpPage.getTotal(), page, size);
    }

}
