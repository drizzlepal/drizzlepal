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

@Repository
public class TagCategoryRepositoryImpl implements TagCategoryRepository {

    private final TagCategoryMapper tagCategoryMapper;
    private final TagCategoryAssembler tagCategoryAssembler;
    private final TokenContextProvider tokenContextProvider;

    public TagCategoryRepositoryImpl(TagCategoryMapper tagCategoryMapper, TagCategoryAssembler tagCategoryAssembler,
            TokenContextProvider tokenContextProvider) {
        this.tagCategoryMapper = tagCategoryMapper;
        this.tagCategoryAssembler = tagCategoryAssembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public TagCategory save(TagCategory category) {
        var dataObject = tagCategoryAssembler.toDataObject(category);
        var existed = tagCategoryMapper.selectById(dataObject.getId());
        LocalDateTime now = LocalDateTime.now();
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        if (existed == null) {
            dataObject.setDeleted(Boolean.FALSE);
            dataObject.setCreatedBy(operatorId);
            dataObject.setCreatedAt(now);
            dataObject.setUpdatedBy(operatorId);
            dataObject.setUpdatedAt(now);
            tagCategoryMapper.insert(dataObject);
        } else {
            dataObject.setDeleted(existed.getDeleted());
            dataObject.setCreatedBy(existed.getCreatedBy());
            dataObject.setCreatedAt(existed.getCreatedAt());
            dataObject.setUpdatedBy(operatorId);
            dataObject.setUpdatedAt(now);
            dataObject.setDeletedBy(existed.getDeletedBy());
            dataObject.setDeletedAt(existed.getDeletedAt());
            tagCategoryMapper.updateById(dataObject);
        }
        return category;
    }

    @Override
    public Optional<TagCategory> findById(TagCategoryId id) {
        var dataObject = tagCategoryMapper.selectById(id.getValue());
        if (dataObject == null || Boolean.TRUE.equals(dataObject.getDeleted())) {
            return Optional.empty();
        }
        return Optional.ofNullable(tagCategoryAssembler.toDomain(dataObject));
    }

    @Override
    public List<TagCategory> findAll() {
        QueryWrapper<TagCategoryDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("sort");
        return tagCategoryMapper.selectList(wrapper).stream().map(tagCategoryAssembler::toDomain).toList();
    }

    @Override
    public boolean existsByNameAndIdNot(String name, TagCategoryId id) {
        LambdaQueryWrapper<TagCategoryDO> wrapper = new LambdaQueryWrapper<TagCategoryDO>()
                .eq(TagCategoryDO::getName, name).eq(TagCategoryDO::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(TagCategoryDO::getId, id.getValue());
        }
        return tagCategoryMapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(TagCategoryId id) {
        var dataObject = new TagCategoryDO();
        dataObject.setId(id.getValue());
        dataObject.setDeleted(Boolean.TRUE);
        dataObject.setDeletedBy(tokenContextProvider.getUserId().orElse(null));
        dataObject.setDeletedAt(LocalDateTime.now());
        dataObject.setUpdatedAt(LocalDateTime.now());
        tagCategoryMapper.updateById(dataObject);
    }

}
