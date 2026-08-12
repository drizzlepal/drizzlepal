package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.domain.model.aggregate.Organization;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationId;
import com.drizzlepal.domains.auth.domain.repository.OrganizationRepository;
import com.drizzlepal.domains.auth.infrastructure.persistence.assembler.OrganizationAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.OrganizationDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.OrganizationMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class OrganizationRepositoryImpl extends BaseMybatisPlusRepository<OrganizationMapper, OrganizationDO>
        implements
            OrganizationRepository {

    private final TokenContextProvider tokenContextProvider;

    public OrganizationRepositoryImpl(OrganizationMapper organizationMapper,
            TokenContextProvider tokenContextProvider) {
        super(organizationMapper);
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public Organization save(Organization organization) {
        OrganizationDO organizationDO = OrganizationAssembler.toDO(organization);
        saveOrUpdate(organizationDO);
        organization.setCreatedAt(organizationDO.getCreatedAt());
        organization.setUpdatedAt(organizationDO.getUpdatedAt());
        organization.setCreatedBy(organizationDO.getCreatedBy());
        organization.setUpdatedBy(organizationDO.getUpdatedBy());
        return organization;
    }

    @Override
    public Optional<Organization> findById(OrganizationId organizationId) {
        return findActiveById(organizationId.getValue()).map(OrganizationAssembler::toDomain);
    }

    @Override
    public List<Organization> findAll() {
        QueryWrapper<OrganizationDO> wrapper = new QueryWrapper<OrganizationDO>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("sort");
        return mapper.selectList(wrapper).stream().map(OrganizationAssembler::toDomain).toList();
    }

    @Override
    public List<Organization> findByParentId(OrganizationId parentId) {
        QueryWrapper<OrganizationDO> wrapper = new QueryWrapper<OrganizationDO>();
        wrapper.eq("parent_id", parentId.getValue());
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("sort");
        return mapper.selectList(wrapper).stream().map(OrganizationAssembler::toDomain).toList();
    }

    @Override
    public boolean existsById(OrganizationId organizationId) {
        return mapper.selectById(organizationId.getValue()) != null;
    }

    @Override
    public boolean existsByNameAndIdNot(String name, OrganizationId id) {
        LambdaQueryWrapper<OrganizationDO> wrapper = new LambdaQueryWrapper<OrganizationDO>()
                .eq(OrganizationDO::getName, name).eq(OrganizationDO::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(OrganizationDO::getId, id.getValue());
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(OrganizationId organizationId) {
        findById(organizationId).ifPresent(organization -> {
            organization.markDeleted(tokenContextProvider.getUserId().orElse(null));
            OrganizationDO organizationDO = new OrganizationDO();
            organizationDO.setId(organization.getId().getValue());
            organizationDO.setDeletedBy(organization.getDeletedBy());
            organizationDO.setDeletedAt(organization.getDeletedAt());
            softDeleteById(organizationDO);
        });
    }

    @Override
    protected void beforeCreate(OrganizationDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(OrganizationDO existed, OrganizationDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
