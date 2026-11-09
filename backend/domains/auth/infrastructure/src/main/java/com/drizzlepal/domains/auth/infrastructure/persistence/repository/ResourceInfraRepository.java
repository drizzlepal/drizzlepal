package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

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
import com.drizzlepal.domains.auth.infrastructure.assembler.ResourceInfraAssembler;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.ResourceInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.ResourceInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class ResourceInfraRepository extends BaseMybatisPlusRepository<ResourceInfraMapper, ResourceInfraDataObj>
        implements ResourceRepositoryDomainRepository, InfrastructureRepository {

    /** 令牌上下文提供者（用于审计操作人）。 */
    private final TokenContextProvider tokenContextProvider;

    /** 构造ResourceInfraRepository。 */
    public ResourceInfraRepository(ResourceInfraMapper resourceMapper, TokenContextProvider tokenContextProvider) {
        super(resourceMapper);
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public ResourceDomainAggregate save(ResourceDomainAggregate resource) {
        ResourceInfraDataObj resourceDO = ResourceInfraAssembler.toDO(resource);
        saveOrUpdate(resourceDO);
        resource.setCreatedAt(resourceDO.getCreatedAt());
        resource.setUpdatedAt(resourceDO.getUpdatedAt());
        resource.setCreatedBy(resourceDO.getCreatedBy());
        resource.setUpdatedBy(resourceDO.getUpdatedBy());
        return resource;
    }

    @Override
    public Optional<ResourceDomainAggregate> findById(ResourceIdDomainValueObj resourceId) {
        return findActiveById(resourceId.getValue()).map(ResourceInfraAssembler::toDomain);
    }

    @Override
    public List<ResourceDomainAggregate> findAll() {
        return mapper.selectList(new QueryWrapper<ResourceInfraDataObj>().eq("deleted", Boolean.FALSE)).stream()
                .map(ResourceInfraAssembler::toDomain).toList();
    }

    @Override
    public void deleteById(ResourceIdDomainValueObj resourceId) {
        findById(resourceId).ifPresent(resource -> {
            resource.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            ResourceInfraDataObj resourceDO = new ResourceInfraDataObj();
            resourceDO.setId(resource.getId().getValue());
            resourceDO.setDeletedBy(resource.getDeletedBy());
            resourceDO.setDeletedAt(resource.getDeletedAt());
            softDeleteById(resourceDO);
        });
    }

    @Override
    protected void beforeCreate(ResourceInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(ResourceInfraDataObj existed, ResourceInfraDataObj current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
        current.setBuiltIn(existed.getBuiltIn());
    }

    @Override
    public PageResult<ResourceDomainAggregate> findPage(int page, int size, String keyword) {
        Page<ResourceInfraDataObj> mpPage = new Page<>(page, size);
        QueryWrapper<ResourceInfraDataObj> wrapper = new QueryWrapper<ResourceInfraDataObj>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        wrapper.orderByAsc("created_at");
        mpPage = mapper.selectPage(mpPage, wrapper);
        List<ResourceDomainAggregate> records = mpPage.getRecords().stream().map(ResourceInfraAssembler::toDomain)
                .toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
