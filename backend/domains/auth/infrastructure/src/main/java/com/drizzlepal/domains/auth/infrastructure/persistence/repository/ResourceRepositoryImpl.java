package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.domain.model.aggregate.ResourceDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.ResourceRepositoryDomainRepository;
import com.drizzlepal.domains.auth.infrastructure.assembler.ResourceAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.ResourceDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.ResourceMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class ResourceRepositoryImpl extends BaseMybatisPlusRepository<ResourceMapper, ResourceDO>
        implements ResourceRepositoryDomainRepository {

    private final TokenContextProvider tokenContextProvider;

    public ResourceRepositoryImpl(ResourceMapper resourceMapper, TokenContextProvider tokenContextProvider) {
        super(resourceMapper);
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public ResourceDomainAggregate save(ResourceDomainAggregate resource) {
        ResourceDO resourceDO = ResourceAssembler.toDO(resource);
        saveOrUpdate(resourceDO);
        resource.setCreatedAt(resourceDO.getCreatedAt());
        resource.setUpdatedAt(resourceDO.getUpdatedAt());
        resource.setCreatedBy(resourceDO.getCreatedBy());
        resource.setUpdatedBy(resourceDO.getUpdatedBy());
        return resource;
    }

    @Override
    public Optional<ResourceDomainAggregate> findById(ResourceIdDomainValueObj resourceId) {
        return findActiveById(resourceId.getValue()).map(ResourceAssembler::toDomain);
    }

    @Override
    public List<ResourceDomainAggregate> findAll() {
        return mapper.selectList(new QueryWrapper<ResourceDO>().eq("deleted", Boolean.FALSE)).stream()
                .map(ResourceAssembler::toDomain).toList();
    }

    @Override
    public void deleteById(ResourceIdDomainValueObj resourceId) {
        findById(resourceId).ifPresent(resource -> {
            resource.markDeleted(tokenContextProvider.getUserId().orElse(null));
            ResourceDO resourceDO = new ResourceDO();
            resourceDO.setId(resource.getId().getValue());
            resourceDO.setDeletedBy(resource.getDeletedBy());
            resourceDO.setDeletedAt(resource.getDeletedAt());
            softDeleteById(resourceDO);
        });
    }

    @Override
    protected void beforeCreate(ResourceDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(ResourceDO existed, ResourceDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
        current.setBuiltIn(existed.getBuiltIn());
    }

    @Override
    public PageResult<ResourceDomainAggregate> findPage(int page, int size, String keyword) {
        Page<ResourceDO> mpPage = new Page<>(page, size);
        QueryWrapper<ResourceDO> wrapper = new QueryWrapper<ResourceDO>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        wrapper.orderByAsc("created_at");
        mpPage = mapper.selectPage(mpPage, wrapper);
        List<ResourceDomainAggregate> records = mpPage.getRecords().stream().map(ResourceAssembler::toDomain).toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
