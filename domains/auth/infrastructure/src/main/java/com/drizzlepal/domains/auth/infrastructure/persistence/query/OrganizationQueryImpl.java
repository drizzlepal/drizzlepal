package com.drizzlepal.domains.auth.infrastructure.persistence.query;

import java.util.List;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.auth.application.model.DomainApplicationPage;
import com.drizzlepal.domains.auth.application.query.OrganizationQuery;
import com.drizzlepal.domains.auth.domain.model.aggregate.Organization;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.OrganizationAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.OrganizationDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.OrganizationMapper;

@Component
public class OrganizationQueryImpl implements OrganizationQuery {

    private final OrganizationMapper organizationMapper;

    public OrganizationQueryImpl(OrganizationMapper organizationMapper) {
        this.organizationMapper = organizationMapper;
    }

    @Override
    public DomainApplicationPage<Organization> findPage(int page, int size, String keyword) {
        Page<OrganizationDO> mpPage = new Page<>(page, size);
        QueryWrapper<OrganizationDO> wrapper = new QueryWrapper<OrganizationDO>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        wrapper.orderByAsc("sort");
        mpPage = organizationMapper.selectPage(mpPage, wrapper);
        List<Organization> records = mpPage.getRecords().stream().map(OrganizationAssembler::toDomain).toList();
        return new DomainApplicationPage<>(records, mpPage.getTotal(), page, size);
    }

}
