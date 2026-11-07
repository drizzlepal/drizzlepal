package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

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
import com.drizzlepal.domains.auth.infrastructure.assembler.OrganizationInfraAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.OrganizationInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.OrganizationTagRelationInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.OrganizationInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.OrganizationTagInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class OrganizationInfraRepository
        extends BaseMybatisPlusRepository<OrganizationInfraMapper, OrganizationInfraDataObj>
        implements OrganizationRepositoryDomainRepository, InfrastructureRepository {

    /** 令牌上下文提供者（用于审计操作人）。 */
    private final TokenContextProvider tokenContextProvider;

    /** 组织标签关系 Mapper。 */
    private final OrganizationTagInfraMapper organizationTagMapper;

    /**
     * 构造 组织仓储实现。
     *
     * @param organizationMapper    组织 Mapper
     * @param tokenContextProvider  令牌上下文提供者
     * @param organizationTagMapper 组织标签关系 Mapper
     */
    public OrganizationInfraRepository(OrganizationInfraMapper organizationMapper,
            TokenContextProvider tokenContextProvider, OrganizationTagInfraMapper organizationTagMapper) {
        super(organizationMapper);
        this.tokenContextProvider = tokenContextProvider;
        this.organizationTagMapper = organizationTagMapper;
    }

    @Override
    public OrganizationDomainAggregate save(OrganizationDomainAggregate organization) {
        OrganizationInfraDataObj organizationDO = OrganizationInfraAssembler.toDO(organization);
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
        return findActiveById(organizationId.getValue()).map(dataObject -> OrganizationInfraAssembler
                .toDomain(dataObject, organizationTagMapper.selectTagIdsByOrganizationId(dataObject.getId())));
    }

    @Override
    public List<OrganizationDomainAggregate> findAll() {
        QueryWrapper<OrganizationInfraDataObj> wrapper = new QueryWrapper<OrganizationInfraDataObj>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("sort");
        return mapper.selectList(wrapper).stream().map(dataObject -> OrganizationInfraAssembler.toDomain(dataObject,
                organizationTagMapper.selectTagIdsByOrganizationId(dataObject.getId()))).toList();
    }

    @Override
    public List<OrganizationDomainAggregate> findByParentId(OrganizationIdDomainValueObj parentId) {
        QueryWrapper<OrganizationInfraDataObj> wrapper = new QueryWrapper<OrganizationInfraDataObj>();
        wrapper.eq("parent_id", parentId.getValue());
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("sort");
        return mapper.selectList(wrapper).stream().map(dataObject -> OrganizationInfraAssembler.toDomain(dataObject,
                organizationTagMapper.selectTagIdsByOrganizationId(dataObject.getId()))).toList();
    }

    @Override
    public boolean existsById(OrganizationIdDomainValueObj organizationId) {
        return mapper.selectById(organizationId.getValue()) != null;
    }

    @Override
    public boolean existsByNameAndIdNot(String name, OrganizationIdDomainValueObj id) {
        LambdaQueryWrapper<OrganizationInfraDataObj> wrapper = new LambdaQueryWrapper<OrganizationInfraDataObj>()
                .eq(OrganizationInfraDataObj::getName, name).eq(OrganizationInfraDataObj::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(OrganizationInfraDataObj::getId, id.getValue());
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(OrganizationIdDomainValueObj organizationId) {
        findById(organizationId).ifPresent(organization -> {
            organization.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            OrganizationInfraDataObj organizationDO = new OrganizationInfraDataObj();
            organizationDO.setId(organization.getId().getValue());
            organizationDO.setDeletedBy(organization.getDeletedBy());
            organizationDO.setDeletedAt(organization.getDeletedAt());
            softDeleteById(organizationDO);
        });
    }

    @Override
    protected void beforeCreate(OrganizationInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(OrganizationInfraDataObj existed, OrganizationInfraDataObj current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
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
            OrganizationTagRelationInfraDataObj relation = new OrganizationTagRelationInfraDataObj();
            relation.setOrganizationId(organizationId);
            relation.setTagId(tagId);
            relation.setCreatedAt(now);
            organizationTagMapper.insert(relation);
        }
    }

    @Override
    public PageResult<OrganizationDomainAggregate> findPage(int page, int size, String keyword) {
        Page<OrganizationInfraDataObj> mpPage = new Page<>(page, size);
        QueryWrapper<OrganizationInfraDataObj> wrapper = new QueryWrapper<OrganizationInfraDataObj>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        wrapper.orderByAsc("sort");
        mpPage = mapper.selectPage(mpPage, wrapper);
        List<OrganizationDomainAggregate> records = mpPage.getRecords().stream()
                .map(dataObject -> OrganizationInfraAssembler.toDomain(dataObject,
                        organizationTagMapper.selectTagIdsByOrganizationId(dataObject.getId())))
                .toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
