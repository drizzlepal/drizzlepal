package com.drizzlepal.domains.tag.infrastructure.persistence.query;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.tag.application.model.DomainApplicationPage;
import com.drizzlepal.domains.tag.application.query.TagQuery;
import com.drizzlepal.domains.tag.domain.exception.TagNotFoundException;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;
import com.drizzlepal.domains.tag.infrastructure.persistence.assembler.TagAssembler;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagDO;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagMapper;

@Component
public class TagQueryImpl implements TagQuery {

    private final TagMapper tagMapper;
    private final TagAssembler tagAssembler;

    public TagQueryImpl(TagMapper tagMapper, TagAssembler tagAssembler) {
        this.tagMapper = tagMapper;
        this.tagAssembler = tagAssembler;
    }

    @Override
    public DomainApplicationPage<Tag> findPage(int page, int size, String keyword, TagCategoryId categoryId) {
        Page<TagDO> mpPage = new Page<>(page, size);
        QueryWrapper<TagDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        if (categoryId != null) {
            wrapper.eq("category_id", categoryId.getValue());
        }
        wrapper.orderByAsc("created_at");
        mpPage = tagMapper.selectPage(mpPage, wrapper);
        List<Tag> records = mpPage.getRecords().stream().map(tagAssembler::toDomain)
                .sorted(Comparator.comparing(Tag::getName)).toList();
        return new DomainApplicationPage<>(records, mpPage.getTotal(), page, size);
    }

    @Override
    public Tag findById(TagId id) {
        Tag tag = tagAssembler.toDomain(tagMapper.selectById(id.getValue()));
        if (tag == null) {
            throw new TagNotFoundException(id.getValue());
        }
        return tag;
    }

}
