package com.drizzlepal.domains.auth.infrastructure.persistence.query;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.auth.application.model.DomainApplicationPage;
import com.drizzlepal.domains.auth.application.query.PermissionQuery;
import com.drizzlepal.domains.auth.domain.model.aggregate.Permission;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.PermissionAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.PermissionDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.PermissionMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.PermissionResourceMapper;

@Component
public class PermissionQueryImpl implements PermissionQuery {

    private final PermissionMapper permissionMapper;

    private final PermissionResourceMapper permissionResourceMapper;

    public PermissionQueryImpl(PermissionMapper permissionMapper, PermissionResourceMapper permissionResourceMapper) {
        this.permissionMapper = permissionMapper;
        this.permissionResourceMapper = permissionResourceMapper;
    }

    @Override
    public DomainApplicationPage<Permission> findPage(int page, int size, String keyword) {
        Page<PermissionDO> mpPage = new Page<>(page, size);
        QueryWrapper<PermissionDO> wrapper = new QueryWrapper<PermissionDO>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        wrapper.orderByAsc("created_at");
        mpPage = permissionMapper.selectPage(mpPage, wrapper);
        List<Permission> records = new ArrayList<>();
        for (PermissionDO permissionDO : mpPage.getRecords()) {
            List<String> resourceIds = permissionResourceMapper.selectResourceIdsByPermissionId(permissionDO.getId());
            records.add(PermissionAssembler.toDomain(permissionDO, resourceIds));
        }
        return new DomainApplicationPage<>(records, mpPage.getTotal(), page, size);
    }

}
