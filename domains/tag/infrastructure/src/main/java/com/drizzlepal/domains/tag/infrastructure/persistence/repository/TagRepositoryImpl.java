package com.drizzlepal.domains.tag.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;
import com.drizzlepal.domains.tag.domain.repository.TagRepository;
import com.drizzlepal.domains.tag.infrastructure.persistence.assembler.TagAssembler;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagDO;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class TagRepositoryImpl extends BaseMybatisPlusRepository<TagMapper, TagDO> implements TagRepository {

    private final TagAssembler tagAssembler;
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造标签仓储实现。
     *
     * @param tagMapper
     *        标签 Mapper
     * @param tagAssembler
     *        标签装配器
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public TagRepositoryImpl(TagMapper tagMapper, TagAssembler tagAssembler,
            TokenContextProvider tokenContextProvider) {
        super(tagMapper);
        this.tagAssembler = tagAssembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public Tag save(Tag tag) {
        TagDO tagDO = tagAssembler.toDataObject(tag);
        saveOrUpdate(tagDO);
        tag.setCreatedAt(tagDO.getCreatedAt());
        tag.setUpdatedAt(tagDO.getUpdatedAt());
        tag.setCreatedBy(tagDO.getCreatedBy());
        tag.setUpdatedBy(tagDO.getUpdatedBy());
        return tag;
    }

    @Override
    public Optional<Tag> findById(TagId id) {
        return findActiveById(id.getValue()).map(tagAssembler::toDomain);
    }

    @Override
    public List<Tag> findAll() {
        QueryWrapper<TagDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("created_at");
        return mapper.selectList(wrapper).stream().map(tagAssembler::toDomain).toList();
    }

    @Override
    public List<Tag> findByCategoryId(TagCategoryId categoryId) {
        QueryWrapper<TagDO> wrapper = new QueryWrapper<>();
        wrapper.eq("category_id", categoryId.getValue());
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("created_at");
        return mapper.selectList(wrapper).stream().map(tagAssembler::toDomain).toList();
    }

    @Override
    public boolean existsByNameAndCategoryIdAndIdNot(String name, TagCategoryId categoryId, TagId id) {
        LambdaQueryWrapper<TagDO> wrapper = new LambdaQueryWrapper<TagDO>().eq(TagDO::getName, name)
                .eq(TagDO::getCategoryId, categoryId.getValue()).eq(TagDO::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(TagDO::getId, id.getValue());
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(TagId id) {
        findById(id).ifPresent(tag -> {
            tag.markDeleted(tokenContextProvider.getUserId().orElse(null));
            TagDO dataObject = new TagDO();
            dataObject.setId(tag.getId().getValue());
            dataObject.setDeletedBy(tag.getDeletedBy());
            dataObject.setDeletedAt(tag.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(TagDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(TagDO existed, TagDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
        current.setBuiltIn(existed.getBuiltIn());
    }

}
