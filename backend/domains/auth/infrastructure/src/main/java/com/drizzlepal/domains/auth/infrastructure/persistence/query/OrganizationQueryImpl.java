package com.drizzlepal.domains.auth.infrastructure.persistence.query;

import java.util.List;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.auth.application.query.OrganizationQuery;
import com.drizzlepal.domains.auth.domain.model.aggregate.Organization;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.OrganizationAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.OrganizationDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.OrganizationMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.OrganizationTagMapper;

@Component
public class OrganizationQueryImpl implements OrganizationQuery {

    private final OrganizationMapper organizationMapper;

    private final OrganizationTagMapper organizationTagMapper;

    public OrganizationQueryImpl(OrganizationMapper organizationMapper, OrganizationTagMapper organizationTagMapper) {
        this.organizationMapper = organizationMapper;
        this.organizationTagMapper = organizationTagMapper;
    }

    @Override
    public PageResult<Organization> findPage(int page, int size, String keyword) {
        Page<OrganizationDO> mpPage = new Page<>(page, size);
        QueryWrapper<OrganizationDO> wrapper = new QueryWrapper<OrganizationDO>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        wrapper.orderByAsc("sort");
        mpPage = organizationMapper.selectPage(mpPage, wrapper);
        List<Organization> records = mpPage.getRecords().stream().map(dataObject -> OrganizationAssembler
                .toDomain(dataObject, organizationTagMapper.selectTagIdsByOrganizationId(dataObject.getId()))).toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
