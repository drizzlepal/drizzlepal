package com.drizzlepal.domains.auth.infrastructure.persistence.query;

import java.util.List;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.auth.application.model.DomainApplicationPage;
import com.drizzlepal.domains.auth.application.query.ResourceQuery;
import com.drizzlepal.domains.auth.domain.model.aggregate.Resource;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.ResourceAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.ResourceDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.ResourceMapper;

@Component
public class ResourceQueryImpl implements ResourceQuery {

    private final ResourceMapper resourceMapper;

    public ResourceQueryImpl(ResourceMapper resourceMapper) {
        this.resourceMapper = resourceMapper;
    }

    @Override
    public DomainApplicationPage<Resource> findPage(int page, int size, String keyword) {
        Page<ResourceDO> mpPage = new Page<>(page, size);
        QueryWrapper<ResourceDO> wrapper = new QueryWrapper<ResourceDO>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        wrapper.orderByAsc("created_at");
        mpPage = resourceMapper.selectPage(mpPage, wrapper);
        List<Resource> records = mpPage.getRecords().stream().map(ResourceAssembler::toDomain).toList();
        return new DomainApplicationPage<>(records, mpPage.getTotal(), page, size);
    }

}
