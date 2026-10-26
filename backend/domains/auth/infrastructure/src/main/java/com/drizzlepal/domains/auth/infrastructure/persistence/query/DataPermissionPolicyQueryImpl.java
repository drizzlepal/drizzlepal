package com.drizzlepal.domains.auth.infrastructure.persistence.query;

import java.util.List;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.auth.application.query.DataPermissionPolicyQuery;
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicy;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.DataPermissionPolicyAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.DataPermissionPolicyDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.DataPermissionPolicyMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

@Component
public class DataPermissionPolicyQueryImpl implements DataPermissionPolicyQuery {

    private final DataPermissionPolicyMapper mapper;

    public DataPermissionPolicyQueryImpl(DataPermissionPolicyMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public PageResult<DataPermissionPolicy> findPage(int page, int size, String roleId, String resourceId) {
        Page<DataPermissionPolicyDO> mpPage = new Page<>(page, size);
        QueryWrapper<DataPermissionPolicyDO> wrapper = new QueryWrapper<DataPermissionPolicyDO>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (roleId != null && !roleId.isBlank()) {
            wrapper.eq("role_id", roleId);
        }
        if (resourceId != null && !resourceId.isBlank()) {
            wrapper.eq("resource_id", resourceId);
        }
        wrapper.orderByAsc("created_at");
        mpPage = mapper.selectPage(mpPage, wrapper);
        List<DataPermissionPolicy> records = mpPage.getRecords().stream().map(DataPermissionPolicyAssembler::toDomain)
                .toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
