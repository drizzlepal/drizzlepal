package com.drizzlepal.domains.tag.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.utils.CollectionUtils;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepositoryDomainRepository;
import com.drizzlepal.domains.tag.infrastructure.assembler.TagCategoryInfraAssembler;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagCategoryInfraDataObj;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class TagCategoryInfraRepository
        extends BaseMybatisPlusRepository<TagCategoryInfraMapper, TagCategoryInfraDataObj>
        implements TagCategoryRepositoryDomainRepository, InfrastructureRepository {

    /**
     * 标签类别装配器。
     */
    private final TagCategoryInfraAssembler tagCategoryAssembler;
    /**
     * 令牌上下文提供者，用于获取当前操作用户身份。
     */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造标签类别仓储实现。
     *
     * @param tagCategoryMapper    标签类别 Mapper
     * @param tagCategoryAssembler 标签类别装配器
     * @param tokenContextProvider 令牌上下文提供者
     */
    public TagCategoryInfraRepository(TagCategoryInfraMapper tagCategoryMapper,
            TagCategoryInfraAssembler tagCategoryAssembler, TokenContextProvider tokenContextProvider) {
        super(tagCategoryMapper);
        this.tagCategoryAssembler = tagCategoryAssembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public TagCategoryDomainAggregate save(TagCategoryDomainAggregate category) {
        TagCategoryInfraDataObj categoryDO = tagCategoryAssembler.toDataObject(category);
        saveOrUpdate(categoryDO);
        category.setCreatedAt(categoryDO.getCreatedAt());
        category.setUpdatedAt(categoryDO.getUpdatedAt());
        category.setCreatedBy(categoryDO.getCreatedBy());
        category.setUpdatedBy(categoryDO.getUpdatedBy());
        return category;
    }

    @Override
    public Optional<TagCategoryDomainAggregate> findById(TagCategoryIdDomainValueObj id) {
        return findActiveById(id.getValue()).map(tagCategoryAssembler::toDomain);
    }

    @Override
    public List<TagCategoryDomainAggregate> findAll() {
        QueryWrapper<TagCategoryInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("sort");
        return mapper.selectList(wrapper).stream().map(tagCategoryAssembler::toDomain).toList();
    }

    @Override
    public boolean existsByNameAndIdNot(String name, TagCategoryIdDomainValueObj id) {
        LambdaQueryWrapper<TagCategoryInfraDataObj> wrapper = new LambdaQueryWrapper<TagCategoryInfraDataObj>()
                .eq(TagCategoryInfraDataObj::getName, name).eq(TagCategoryInfraDataObj::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(TagCategoryInfraDataObj::getId, id.getValue());
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(TagCategoryIdDomainValueObj id) {
        findById(id).ifPresent(category -> {
            category.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            TagCategoryInfraDataObj dataObject = new TagCategoryInfraDataObj();
            dataObject.setId(category.getId().getValue());
            dataObject.setDeletedBy(category.getDeletedBy());
            dataObject.setDeletedAt(category.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(TagCategoryInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(TagCategoryInfraDataObj existed, TagCategoryInfraDataObj current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
        current.setBuiltIn(existed.getBuiltIn());
    }

    @Override
    public PageResult<TagCategoryDomainAggregate> findPage(int page, int size, String keyword, Boolean selfOnly,
            String operatorId, Set<String> blackCategoryIds, Set<String> whiteCategoryIds) {
        Page<TagCategoryInfraDataObj> mpPage = new Page<>(page, size);
        QueryWrapper<TagCategoryInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        applyScope(wrapper, selfOnly, operatorId, blackCategoryIds, whiteCategoryIds);
        wrapper.orderByAsc("sort");
        mpPage = mapper.selectPage(mpPage, wrapper);
        List<TagCategoryDomainAggregate> records = mpPage.getRecords().stream().map(tagCategoryAssembler::toDomain)
                .sorted(Comparator.comparingInt(TagCategoryDomainAggregate::getSort)
                        .thenComparing(TagCategoryDomainAggregate::getName))
                .toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

    private void applyScope(QueryWrapper<TagCategoryInfraDataObj> wrapper, Boolean selfOnly, String operatorId,
            Set<String> blackCategoryIds, Set<String> whiteCategoryIds) {
        if (selfOnly != null && selfOnly) {
            wrapper.eq("created_by", operatorId);
        }
        if (CollectionUtils.isNotEmpty(blackCategoryIds)) {
            wrapper.notIn("id", blackCategoryIds);
        }
        if (CollectionUtils.isNotEmpty(whiteCategoryIds)) {
            wrapper.in("id", whiteCategoryIds);
        }
    }
}
