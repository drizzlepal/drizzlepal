package com.drizzlepal.domains.tag.infrastructure.persistence.query;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.tag.application.authorization.TagDataScopeResult;
import com.drizzlepal.domains.tag.application.query.TagCategoryQuery;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotFoundException;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.infrastructure.persistence.assembler.TagCategoryAssembler;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagCategoryDO;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryMapper;

@Component
public class TagCategoryQueryImpl implements TagCategoryQuery {

    private final TagCategoryMapper tagCategoryMapper;
    private final TagCategoryAssembler tagCategoryAssembler;

    public TagCategoryQueryImpl(TagCategoryMapper tagCategoryMapper, TagCategoryAssembler tagCategoryAssembler) {
        this.tagCategoryMapper = tagCategoryMapper;
        this.tagCategoryAssembler = tagCategoryAssembler;
    }

    @Override
    public PageResult<TagCategory> findPage(int page, int size, String keyword, TagDataScopeResult scope) {
        Page<TagCategoryDO> mpPage = new Page<>(page, size);
        QueryWrapper<TagCategoryDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        applyScope(wrapper, scope);
        wrapper.orderByAsc("sort");
        mpPage = tagCategoryMapper.selectPage(mpPage, wrapper);
        List<TagCategory> records = mpPage.getRecords().stream().map(tagCategoryAssembler::toDomain)
                .sorted(Comparator.comparingInt(TagCategory::getSort).thenComparing(TagCategory::getName)).toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

    private void applyScope(QueryWrapper<TagCategoryDO> wrapper, TagDataScopeResult scope) {
        if (scope == null) {
            return;
        }
        if (scope.isSelfOnly()) {
            wrapper.eq("created_by", scope.getOperatorId());
        }
        if (!scope.getCategoryBlacklist().isEmpty()) {
            wrapper.notIn("id", scope.getCategoryBlacklist());
        }
        if (!scope.getCategoryWhitelist().isEmpty()) {
            wrapper.in("id", scope.getCategoryWhitelist());
        }
    }

    @Override
    public TagCategory findById(TagCategoryId id) {
        TagCategory category = tagCategoryAssembler.toDomain(tagCategoryMapper.selectById(id.getValue()));
        if (category == null) {
            throw new TagCategoryNotFoundException(id.getValue());
        }
        return category;
    }

}
