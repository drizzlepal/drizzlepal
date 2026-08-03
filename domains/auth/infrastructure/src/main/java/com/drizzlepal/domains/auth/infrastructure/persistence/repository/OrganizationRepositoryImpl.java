package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.domains.auth.domain.model.aggregate.Organization;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationId;
import com.drizzlepal.domains.auth.domain.repository.OrganizationRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.OrganizationAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.OrganizationDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.OrganizationMapper;

@Repository
public class OrganizationRepositoryImpl implements OrganizationRepository {

    private final OrganizationMapper organizationMapper;

    public OrganizationRepositoryImpl(OrganizationMapper organizationMapper) {
        this.organizationMapper = organizationMapper;
    }

    @Override
    public Organization save(Organization organization) {
        OrganizationDO organizationDO = OrganizationAssembler.toDO(organization);
        OrganizationDO existed = organizationMapper.selectById(organizationDO.getId());
        LocalDateTime now = LocalDateTime.now();
        if (existed == null) {
            organizationDO.setCreatedAt(now);
            organizationDO.setUpdatedAt(now);
            organizationDO.setDeleted(Boolean.FALSE);
            organizationMapper.insert(organizationDO);
        } else {
            organizationDO.setCreatedAt(existed.getCreatedAt());
            organizationDO.setUpdatedAt(now);
            organizationDO.setDeleted(existed.getDeleted());
            organizationMapper.updateById(organizationDO);
        }
        return organization;
    }

    @Override
    public Optional<Organization> findById(OrganizationId organizationId) {
        OrganizationDO organizationDO = organizationMapper.selectById(organizationId.getValue());
        if (organizationDO == null || Boolean.TRUE.equals(organizationDO.getDeleted())) {
            return Optional.empty();
        }
        return Optional.of(OrganizationAssembler.toDomain(organizationDO));
    }

    @Override
    public List<Organization> findAll() {
        QueryWrapper<OrganizationDO> wrapper = new QueryWrapper<OrganizationDO>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("sort");
        return organizationMapper.selectList(wrapper).stream().map(OrganizationAssembler::toDomain).toList();
    }

    @Override
    public List<Organization> findByParentId(OrganizationId parentId) {
        QueryWrapper<OrganizationDO> wrapper = new QueryWrapper<OrganizationDO>();
        wrapper.eq("parent_id", parentId.getValue());
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("sort");
        return organizationMapper.selectList(wrapper).stream().map(OrganizationAssembler::toDomain).toList();
    }

    @Override
    public boolean existsById(OrganizationId organizationId) {
        return organizationMapper.selectById(organizationId.getValue()) != null;
    }

    @Override
    public boolean existsByNameAndIdNot(String name, OrganizationId id) {
        LambdaQueryWrapper<OrganizationDO> wrapper = new LambdaQueryWrapper<OrganizationDO>()
                .eq(OrganizationDO::getName, name).eq(OrganizationDO::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(OrganizationDO::getId, id.getValue());
        }
        return organizationMapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(OrganizationId organizationId) {
        OrganizationDO organizationDO = new OrganizationDO();
        organizationDO.setId(organizationId.getValue());
        organizationDO.setDeleted(Boolean.TRUE);
        organizationDO.setUpdatedAt(LocalDateTime.now());
        organizationMapper.updateById(organizationDO);
    }

}
