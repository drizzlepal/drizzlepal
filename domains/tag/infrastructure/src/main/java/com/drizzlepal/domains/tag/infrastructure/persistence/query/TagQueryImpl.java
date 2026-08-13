package com.drizzlepal.domains.tag.infrastructure.persistence.query;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.tag.application.authorization.TagDataScopeResult;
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
    public PageResult<Tag> findPage(int page, int size, String keyword, TagCategoryId categoryId,
            TagDataScopeResult scope) {
        Page<TagDO> mpPage = new Page<>(page, size);
        QueryWrapper<TagDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        if (categoryId != null) {
            wrapper.eq("category_id", categoryId.getValue());
        }
        applyScope(wrapper, scope);
        wrapper.orderByAsc("created_at");
        mpPage = tagMapper.selectPage(mpPage, wrapper);
        List<Tag> records = mpPage.getRecords().stream().map(tagAssembler::toDomain)
                .sorted(Comparator.comparing(Tag::getName)).toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

    private void applyScope(QueryWrapper<TagDO> wrapper, TagDataScopeResult scope) {
        if (scope == null) {
            return;
        }
        if (scope.isSelfOnly()) {
            wrapper.eq("created_by", scope.getOperatorId());
        }
        if (!scope.getCategoryBlacklist().isEmpty()) {
            wrapper.notIn("category_id", scope.getCategoryBlacklist());
        }
        if (!scope.getCategoryWhitelist().isEmpty()) {
            wrapper.in("category_id", scope.getCategoryWhitelist());
        }
        if (!scope.getTagBlacklist().isEmpty()) {
            wrapper.notIn("id", scope.getTagBlacklist());
        }
        if (!scope.getTagWhitelist().isEmpty()) {
            wrapper.in("id", scope.getTagWhitelist());
        }
    }

    @Override
    public Tag findById(TagId id) {
        Tag tag = tagAssembler.toDomain(tagMapper.selectById(id.getValue()));
        if (tag == null) {
            throw new TagNotFoundException(id.getValue());
        }
        return tag;
    }

    @Override
    public List<Tag> findByIds(List<TagId> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        QueryWrapper<TagDO> wrapper = new QueryWrapper<>();
        wrapper.in("id", ids.stream().map(TagId::getValue).toList());
        wrapper.eq("deleted", Boolean.FALSE);
        return tagMapper.selectList(wrapper).stream().map(tagAssembler::toDomain).toList();
    }

}
