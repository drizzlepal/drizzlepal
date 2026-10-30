package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.domain.model.aggregate.OrganizationDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.OrganizationRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.assembler.OrganizationAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.OrganizationDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.OrganizationTagRelationDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.OrganizationMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.OrganizationTagMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class OrganizationRepositoryImpl extends BaseMybatisPlusRepository<OrganizationMapper, OrganizationDO>
        implements OrganizationRepositoryDomainRepository {

    private final TokenContextProvider tokenContextProvider;

    private final OrganizationTagMapper organizationTagMapper;

    /**
     * 构造 组织仓储实现。
     *
     * @param organizationMapper    组织 Mapper
     * @param tokenContextProvider  令牌上下文提供者
     * @param organizationTagMapper 组织标签关系 Mapper
     */
    public OrganizationRepositoryImpl(OrganizationMapper organizationMapper, TokenContextProvider tokenContextProvider,
            OrganizationTagMapper organizationTagMapper) {
        super(organizationMapper);
        this.tokenContextProvider = tokenContextProvider;
        this.organizationTagMapper = organizationTagMapper;
    }

    @Override
    public OrganizationDomainAggregate save(OrganizationDomainAggregate organization) {
        OrganizationDO organizationDO = OrganizationAssembler.toDO(organization);
        saveOrUpdate(organizationDO);
        organization.setCreatedAt(organizationDO.getCreatedAt());
        organization.setUpdatedAt(organizationDO.getUpdatedAt());
        organization.setCreatedBy(organizationDO.getCreatedBy());
        organization.setUpdatedBy(organizationDO.getUpdatedBy());
        replaceTags(organization.getId().getValue(), organization.getTagIds());
        return organization;
    }

    @Override
    public Optional<OrganizationDomainAggregate> findById(OrganizationIdDomainValueObj organizationId) {
        return findActiveById(organizationId.getValue()).map(dataObject -> OrganizationAssembler.toDomain(dataObject,
                organizationTagMapper.selectTagIdsByOrganizationId(dataObject.getId())));
    }

    @Override
    public List<OrganizationDomainAggregate> findAll() {
        QueryWrapper<OrganizationDO> wrapper = new QueryWrapper<OrganizationDO>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("sort");
        return mapper.selectList(wrapper).stream().map(dataObject -> OrganizationAssembler.toDomain(dataObject,
                organizationTagMapper.selectTagIdsByOrganizationId(dataObject.getId()))).toList();
    }

    @Override
    public List<OrganizationDomainAggregate> findByParentId(OrganizationIdDomainValueObj parentId) {
        QueryWrapper<OrganizationDO> wrapper = new QueryWrapper<OrganizationDO>();
        wrapper.eq("parent_id", parentId.getValue());
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("sort");
        return mapper.selectList(wrapper).stream().map(dataObject -> OrganizationAssembler.toDomain(dataObject,
                organizationTagMapper.selectTagIdsByOrganizationId(dataObject.getId()))).toList();
    }

    @Override
    public boolean existsById(OrganizationIdDomainValueObj organizationId) {
        return mapper.selectById(organizationId.getValue()) != null;
    }

    @Override
    public boolean existsByNameAndIdNot(String name, OrganizationIdDomainValueObj id) {
        LambdaQueryWrapper<OrganizationDO> wrapper = new LambdaQueryWrapper<OrganizationDO>()
                .eq(OrganizationDO::getName, name).eq(OrganizationDO::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(OrganizationDO::getId, id.getValue());
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(OrganizationIdDomainValueObj organizationId) {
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

    private void replaceTags(String organizationId, List<String> tagIds) {
        organizationTagMapper.deleteByOrganizationId(organizationId);
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        for (String tagId : tagIds) {
            OrganizationTagRelationDO relation = new OrganizationTagRelationDO();
            relation.setOrganizationId(organizationId);
            relation.setTagId(tagId);
            relation.setCreatedAt(now);
            organizationTagMapper.insert(relation);
        }
    }

    @Override
    public PageResult<OrganizationDomainAggregate> findPage(int page, int size, String keyword) {
        Page<OrganizationDO> mpPage = new Page<>(page, size);
        QueryWrapper<OrganizationDO> wrapper = new QueryWrapper<OrganizationDO>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        wrapper.orderByAsc("sort");
        mpPage = mapper.selectPage(mpPage, wrapper);
        List<OrganizationDomainAggregate> records = mpPage.getRecords().stream().map(dataObject -> OrganizationAssembler
                .toDomain(dataObject, organizationTagMapper.selectTagIdsByOrganizationId(dataObject.getId()))).toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
