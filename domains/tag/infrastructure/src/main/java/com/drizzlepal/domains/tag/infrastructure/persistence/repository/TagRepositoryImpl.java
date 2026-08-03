package com.drizzlepal.domains.tag.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;
import com.drizzlepal.domains.tag.domain.repository.TagRepository;
import com.drizzlepal.domains.tag.infrastructure.persistence.assembler.TagAssembler;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagDO;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagMapper;

@Repository
public class TagRepositoryImpl implements TagRepository {

    private final TagMapper tagMapper;
    private final TagAssembler tagAssembler;

    public TagRepositoryImpl(TagMapper tagMapper, TagAssembler tagAssembler) {
        this.tagMapper = tagMapper;
        this.tagAssembler = tagAssembler;
    }

    @Override
    public Tag save(Tag tag) {
        var dataObject = tagAssembler.toDataObject(tag);
        var existed = tagMapper.selectById(dataObject.getId());
        LocalDateTime now = LocalDateTime.now();
        if (existed == null) {
            dataObject.setDeleted(Boolean.FALSE);
            dataObject.setCreatedAt(now);
            dataObject.setUpdatedAt(now);
            tagMapper.insert(dataObject);
        } else {
            dataObject.setDeleted(existed.getDeleted());
            dataObject.setCreatedAt(existed.getCreatedAt());
            dataObject.setUpdatedAt(now);
            tagMapper.updateById(dataObject);
        }
        return tag;
    }

    @Override
    public Optional<Tag> findById(TagId id) {
        var dataObject = tagMapper.selectById(id.getValue());
        if (dataObject == null || Boolean.TRUE.equals(dataObject.getDeleted())) {
            return Optional.empty();
        }
        return Optional.ofNullable(tagAssembler.toDomain(dataObject));
    }

    @Override
    public List<Tag> findAll() {
        QueryWrapper<TagDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("created_at");
        return tagMapper.selectList(wrapper).stream().map(tagAssembler::toDomain).toList();
    }

    @Override
    public List<Tag> findByCategoryId(TagCategoryId categoryId) {
        QueryWrapper<TagDO> wrapper = new QueryWrapper<>();
        wrapper.eq("category_id", categoryId.getValue());
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("created_at");
        return tagMapper.selectList(wrapper).stream().map(tagAssembler::toDomain).toList();
    }

    @Override
    public void deleteById(TagId id) {
        var dataObject = new TagDO();
        dataObject.setId(id.getValue());
        dataObject.setDeleted(Boolean.TRUE);
        dataObject.setUpdatedAt(LocalDateTime.now());
        tagMapper.updateById(dataObject);
    }

}
