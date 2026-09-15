package com.drizzlepal.domains.tag.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;
import com.drizzlepal.domains.tag.infrastructure.persistence.assembler.TagCategoryAssembler;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagCategoryDO;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class TagCategoryRepositoryImpl extends BaseMybatisPlusRepository<TagCategoryMapper, TagCategoryDO>
        implements
            TagCategoryRepository {

    private final TagCategoryAssembler tagCategoryAssembler;
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造标签类别仓储实现。
     *
     * @param tagCategoryMapper
     *        标签类别 Mapper
     * @param tagCategoryAssembler
     *        标签类别装配器
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public TagCategoryRepositoryImpl(TagCategoryMapper tagCategoryMapper, TagCategoryAssembler tagCategoryAssembler,
            TokenContextProvider tokenContextProvider) {
        super(tagCategoryMapper);
        this.tagCategoryAssembler = tagCategoryAssembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public TagCategory save(TagCategory category) {
        TagCategoryDO categoryDO = tagCategoryAssembler.toDataObject(category);
        saveOrUpdate(categoryDO);
        category.setCreatedAt(categoryDO.getCreatedAt());
        category.setUpdatedAt(categoryDO.getUpdatedAt());
        category.setCreatedBy(categoryDO.getCreatedBy());
        category.setUpdatedBy(categoryDO.getUpdatedBy());
        return category;
    }

    @Override
    public Optional<TagCategory> findById(TagCategoryId id) {
        return findActiveById(id.getValue()).map(tagCategoryAssembler::toDomain);
    }

    @Override
    public List<TagCategory> findAll() {
        QueryWrapper<TagCategoryDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("sort");
        return mapper.selectList(wrapper).stream().map(tagCategoryAssembler::toDomain).toList();
    }

    @Override
    public boolean existsByNameAndIdNot(String name, TagCategoryId id) {
        LambdaQueryWrapper<TagCategoryDO> wrapper = new LambdaQueryWrapper<TagCategoryDO>()
                .eq(TagCategoryDO::getName, name).eq(TagCategoryDO::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(TagCategoryDO::getId, id.getValue());
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(TagCategoryId id) {
        findById(id).ifPresent(category -> {
            category.markDeleted(tokenContextProvider.getUserId().orElse(null));
            TagCategoryDO dataObject = new TagCategoryDO();
            dataObject.setId(category.getId().getValue());
            dataObject.setDeletedBy(category.getDeletedBy());
            dataObject.setDeletedAt(category.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(TagCategoryDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(TagCategoryDO existed, TagCategoryDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
        current.setBuiltIn(existed.getBuiltIn());
    }

}
