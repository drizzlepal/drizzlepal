package com.drizzlepal.domains.tag.infrastructure.persistence.query;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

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
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagAliasMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryRelMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagMapper;

@Component
public class TagQueryImpl implements TagQuery {

    private static final String REL_TAG_SUBQUERY = "SELECT tag_id FROM tag_category_rel WHERE category_id IN (%s)";

    private final TagMapper tagMapper;
    private final TagAssembler tagAssembler;
    private final TagCategoryRelMapper tagCategoryRelMapper;
    private final TagAliasMapper tagAliasMapper;

    /**
     * 构造标签查询实现。
     *
     * @param tagMapper
     *        标签 Mapper
     * @param tagAssembler
     *        标签装配器
     * @param tagCategoryRelMapper
     *        标签类别关联 Mapper
     * @param tagAliasMapper
     *        标签别名 Mapper
     */
    public TagQueryImpl(TagMapper tagMapper, TagAssembler tagAssembler, TagCategoryRelMapper tagCategoryRelMapper,
            TagAliasMapper tagAliasMapper) {
        this.tagMapper = tagMapper;
        this.tagAssembler = tagAssembler;
        this.tagCategoryRelMapper = tagCategoryRelMapper;
        this.tagAliasMapper = tagAliasMapper;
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
            wrapper.inSql("id", String.format(REL_TAG_SUBQUERY, quote(categoryId.getValue())));
        }
        applyScope(wrapper, scope);
        wrapper.orderByAsc("created_at");
        mpPage = tagMapper.selectPage(mpPage, wrapper);
        List<Tag> records = mpPage.getRecords().stream().map(this::toDomainWithCategories)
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
            wrapper.notInSql("id", String.format(REL_TAG_SUBQUERY, quoteAll(scope.getCategoryBlacklist())));
        }
        if (!scope.getCategoryWhitelist().isEmpty()) {
            wrapper.inSql("id", String.format(REL_TAG_SUBQUERY, quoteAll(scope.getCategoryWhitelist())));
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
        TagDO dataObject = tagMapper.selectById(id.getValue());
        if (dataObject == null) {
            throw new TagNotFoundException(id.getValue());
        }
        return toDomainWithCategories(dataObject);
    }

    @Override
    public List<Tag> findByIds(List<TagId> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        QueryWrapper<TagDO> wrapper = new QueryWrapper<>();
        wrapper.in("id", ids.stream().map(TagId::getValue).toList());
        wrapper.eq("deleted", Boolean.FALSE);
        return tagMapper.selectList(wrapper).stream().map(this::toDomainWithCategories).toList();
    }

    private Tag toDomainWithCategories(TagDO dataObject) {
        Set<TagCategoryId> categoryIds = tagCategoryRelMapper.selectCategoryIdsByTagId(dataObject.getId()).stream()
                .map(TagCategoryId::new).collect(Collectors.toCollection(java.util.LinkedHashSet::new));
        java.util.Set<String> aliases = tagAliasMapper.selectAliasesByTagId(dataObject.getId()).stream()
                .collect(Collectors.toCollection(java.util.LinkedHashSet::new));
        int usageCount = dataObject.getUsageCount() == null ? 0 : dataObject.getUsageCount();
        return tagAssembler.toDomain(dataObject, categoryIds, aliases, usageCount);
    }

    private String quote(String value) {
        return "'" + value.replace("'", "''") + "'";
    }

    private String quoteAll(Set<String> values) {
        return values.stream().map(this::quote).collect(Collectors.joining(","));
    }

}
