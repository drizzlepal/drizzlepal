package com.drizzlepal.domains.tag.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.utils.CollectionUtils;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.repository.TagRepositoryDomainRepository;
import com.drizzlepal.domains.tag.infrastructure.assembler.TagInfraAssembler;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagAliasInfraDataObj;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagCategoryRelInfraDataObj;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagInfraDataObj;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagAliasInfraMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryInfraMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagCategoryRelInfraMapper;
import com.drizzlepal.domains.tag.infrastructure.persistence.mapper.TagInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

@Repository
public class TagInfraRepository extends BaseMybatisPlusRepository<TagInfraMapper, TagInfraDataObj>
        implements TagRepositoryDomainRepository {

    /**
     * 按类别ID查询标签ID的子查询模板。
     */
    private static final String REL_TAG_SUBQUERY = "SELECT tag_id FROM tag.tag_category_rel WHERE category_id IN (%s)";

    /**
     * 标签装配器。
     */
    private final TagInfraAssembler tagAssembler;
    /**
     * 令牌上下文提供者，用于获取当前操作用户身份。
     */
    private final TokenContextProvider tokenContextProvider;
    /**
     * 标签类别 Mapper。
     */
    private final TagCategoryInfraMapper tagCategoryMapper;
    /**
     * 标签类别关联 Mapper。
     */
    private final TagCategoryRelInfraMapper tagCategoryRelMapper;
    /**
     * 标签别名 Mapper。
     */
    private final TagAliasInfraMapper tagAliasMapper;

    /**
     * 构造标签仓储实现。
     *
     * @param tagMapper            标签 Mapper
     * @param tagAssembler         标签装配器
     * @param tokenContextProvider 令牌上下文提供者
     * @param tagCategoryMapper    标签类别 Mapper
     * @param tagCategoryRelMapper 标签类别关联 Mapper
     * @param tagAliasMapper       标签别名 Mapper
     */
    public TagInfraRepository(TagInfraMapper tagMapper, TagInfraAssembler tagAssembler,
            TokenContextProvider tokenContextProvider, TagCategoryInfraMapper tagCategoryMapper,
            TagCategoryRelInfraMapper tagCategoryRelMapper, TagAliasInfraMapper tagAliasMapper) {
        super(tagMapper);
        this.tagAssembler = tagAssembler;
        this.tokenContextProvider = tokenContextProvider;
        this.tagCategoryMapper = tagCategoryMapper;
        this.tagCategoryRelMapper = tagCategoryRelMapper;
        this.tagAliasMapper = tagAliasMapper;
    }

    @Override
    @Transactional
    public TagDomainAggregate save(TagDomainAggregate tag) {
        TagInfraDataObj tagDO = tagAssembler.toDataObject(tag);
        saveOrUpdate(tagDO);
        saveCategoryRels(tag.getId().getValue(), tag);
        saveAliases(tag.getId().getValue(), tag);
        tag.setCreatedAt(tagDO.getCreatedAt());
        tag.setUpdatedAt(tagDO.getUpdatedAt());
        tag.setCreatedBy(tagDO.getCreatedBy());
        tag.setUpdatedBy(tagDO.getUpdatedBy());
        return tag;
    }

    @Override
    public Optional<TagDomainAggregate> findById(TagIdDomainValueObj id) {
        return findActiveById(id.getValue()).map(dataObject -> toDomainWithCategories(dataObject));
    }

    @Override
    public List<TagDomainAggregate> findAll() {
        QueryWrapper<TagInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("created_at");
        return toDomainsWithCategories(mapper.selectList(wrapper));
    }

    @Override
    public List<TagDomainAggregate> findByCategoryId(TagCategoryIdDomainValueObj categoryId) {
        List<String> tagIds = tagCategoryRelMapper.selectTagIdsByCategoryId(categoryId.getValue());
        if (tagIds.isEmpty()) {
            return List.of();
        }
        QueryWrapper<TagInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.in("id", tagIds);
        wrapper.eq("deleted", Boolean.FALSE);
        wrapper.orderByAsc("created_at");
        return toDomainsWithCategories(mapper.selectList(wrapper));
    }

    @Override
    public boolean existsByNameAndIdNot(String name, TagIdDomainValueObj id) {
        LambdaQueryWrapper<TagInfraDataObj> wrapper = new LambdaQueryWrapper<TagInfraDataObj>()
                .eq(TagInfraDataObj::getName, name).eq(TagInfraDataObj::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(TagInfraDataObj::getId, id.getValue());
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public boolean existsBySlugAndIdNot(String slug, TagIdDomainValueObj id) {
        if (slug == null || slug.isBlank()) {
            return false;
        }
        LambdaQueryWrapper<TagInfraDataObj> wrapper = new LambdaQueryWrapper<TagInfraDataObj>()
                .eq(TagInfraDataObj::getSlug, slug).eq(TagInfraDataObj::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(TagInfraDataObj::getId, id.getValue());
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public List<String> findColorsByIdNot(TagIdDomainValueObj id) {
        LambdaQueryWrapper<TagInfraDataObj> wrapper = new LambdaQueryWrapper<TagInfraDataObj>()
                .select(TagInfraDataObj::getColor)
                .isNotNull(TagInfraDataObj::getColor)
                .ne(TagInfraDataObj::getColor, "")
                .eq(TagInfraDataObj::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(TagInfraDataObj::getId, id.getValue());
        }
        return mapper.selectList(wrapper).stream().map(TagInfraDataObj::getColor).toList();
    }

    @Override
    public boolean existsByAnyCategoryId(TagCategoryIdDomainValueObj categoryId) {
        return tagCategoryRelMapper.countByCategoryId(categoryId.getValue()) > 0;
    }

    @Override
    public boolean existsByAliasAndIdNot(String alias, TagIdDomainValueObj id) {
        if (alias == null || alias.isBlank()) {
            return false;
        }
        String existing = tagAliasMapper.selectTagIdByAlias(alias.trim());
        return existing != null && (id == null || !existing.equals(id.getValue()));
    }

    @Override
    public Optional<TagDomainAggregate> findByAlias(String alias) {
        if (alias == null || alias.isBlank()) {
            return Optional.empty();
        }
        String tagId = tagAliasMapper.selectTagIdByAlias(alias.trim());
        return tagId == null ? Optional.empty() : findById(new TagIdDomainValueObj(tagId));
    }

    @Override
    public Set<TagCategoryIdDomainValueObj> findCategoryIdsByTagId(TagIdDomainValueObj id) {
        return tagCategoryRelMapper.selectCategoryIdsByTagId(id.getValue()).stream()
                .map(TagCategoryIdDomainValueObj::new)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
    }

    @Override
    public Set<String> findAliasesByTagId(TagIdDomainValueObj id) {
        return new LinkedHashSet<>(tagAliasMapper.selectAliasesByTagId(id.getValue()));
    }

    @Override
    @Transactional
    public void deleteById(TagIdDomainValueObj id) {
        findById(id).ifPresent(tag -> {
            tag.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            TagInfraDataObj dataObject = new TagInfraDataObj();
            dataObject.setId(tag.getId().getValue());
            dataObject.setDeletedBy(tag.getDeletedBy());
            dataObject.setDeletedAt(tag.getDeletedAt());
            softDeleteById(dataObject);
            tagCategoryRelMapper.deleteByTagId(id.getValue());
            tagAliasMapper.deleteByTagId(id.getValue());
        });
    }

    @Override
    public void updateUsageCount(TagIdDomainValueObj id, int usageCount) {
        mapper.updateUsageCount(id.getValue(), usageCount);
    }

    /**
     * 批量把标签数据对象映射为领域聚合，分类与别名各查一次。
     *
     * <p>逐条的 {@code toDomainWithCategories} 每条要发两次查询（分类 + 别名），列表页 100 个标签
     * 就是 200 次往返；实测公开内容分页 77 行被这一项拖到 ~800ms。</p>
     *
     * @param dataObjects 标签数据对象列表
     * @return 领域聚合列表
     */
    private List<TagDomainAggregate> toDomainsWithCategories(List<TagInfraDataObj> dataObjects) {
        if (dataObjects.isEmpty()) {
            return List.of();
        }
        List<String> tagIds = dataObjects.stream().map(TagInfraDataObj::getId).toList();
        Map<String, Set<TagCategoryIdDomainValueObj>> categoriesByTag = new HashMap<>();
        for (TagCategoryRelInfraDataObj relation : tagCategoryRelMapper.selectByTagIds(tagIds)) {
            categoriesByTag.computeIfAbsent(relation.getTagId(), key -> new LinkedHashSet<>())
                    .add(new TagCategoryIdDomainValueObj(relation.getCategoryId()));
        }
        Map<String, Set<String>> aliasesByTag = new HashMap<>();
        for (TagAliasInfraDataObj alias : tagAliasMapper.selectByTagIds(tagIds)) {
            aliasesByTag.computeIfAbsent(alias.getTagId(), key -> new LinkedHashSet<>()).add(alias.getAlias());
        }
        return dataObjects.stream()
                .map(dataObject -> toDomain(dataObject, categoriesByTag.getOrDefault(dataObject.getId(),
                        new LinkedHashSet<>()), aliasesByTag.getOrDefault(dataObject.getId(), new LinkedHashSet<>())))
                .toList();
    }

    private TagDomainAggregate toDomain(TagInfraDataObj dataObject, Set<TagCategoryIdDomainValueObj> categoryIds,
            Set<String> aliases) {
        int usageCount = dataObject.getUsageCount() == null ? 0 : dataObject.getUsageCount();
        return tagAssembler.toDomain(dataObject, categoryIds, aliases, usageCount);
    }

    private TagDomainAggregate toDomainWithCategories(TagInfraDataObj dataObject) {
        Set<TagCategoryIdDomainValueObj> categoryIds = tagCategoryRelMapper.selectCategoryIdsByTagId(dataObject.getId())
                .stream().map(TagCategoryIdDomainValueObj::new)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        Set<String> aliases = tagAliasMapper.selectAliasesByTagId(dataObject.getId()).stream()
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        int usageCount = dataObject.getUsageCount() == null ? 0 : dataObject.getUsageCount();
        return tagAssembler.toDomain(dataObject, categoryIds, aliases, usageCount);
    }

    private void saveCategoryRels(String tagId, TagDomainAggregate tag) {
        tagCategoryRelMapper.deleteByTagId(tagId);
        for (TagCategoryIdDomainValueObj categoryId : tag.getCategoryIds()) {
            tagCategoryRelMapper.insertIgnore(tagId, categoryId.getValue());
        }
    }

    private void saveAliases(String tagId, TagDomainAggregate tag) {
        tagAliasMapper.deleteByTagId(tagId);
        for (String alias : tag.getAliases()) {
            tagAliasMapper.insertIgnore(tagId, alias);
        }
    }

    @Override
    protected void beforeCreate(TagInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(TagInfraDataObj existed, TagInfraDataObj current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
        current.setBuiltIn(existed.getBuiltIn());
    }

    private String quote(String value) {
        return "'" + value.replace("'", "''") + "'";
    }

    private String quoteAll(Set<String> values) {
        return values.stream().map(this::quote).collect(Collectors.joining(","));
    }

    private void applyScope(QueryWrapper<TagInfraDataObj> wrapper, Boolean selfOnly, String operatorId,
            Set<String> blackCategoryIds, Set<String> whiteCategoryIds, Set<String> blackTagIds,
            Set<String> whiteTagIds) {
        if (selfOnly != null && selfOnly) {
            wrapper.eq("created_by", operatorId);
        }
        if (CollectionUtils.isNotEmpty(blackCategoryIds)) {
            wrapper.notInSql("id", String.format(REL_TAG_SUBQUERY, quoteAll(blackCategoryIds)));
        }
        if (CollectionUtils.isNotEmpty(whiteCategoryIds)) {
            wrapper.inSql("id", String.format(REL_TAG_SUBQUERY, quoteAll(whiteCategoryIds)));
        }
        if (CollectionUtils.isNotEmpty(blackTagIds)) {
            wrapper.notIn("id", blackTagIds);
        }
        if (CollectionUtils.isNotEmpty(whiteTagIds)) {
            wrapper.in("id", whiteTagIds);
        }
    }

    @Override
    public PageResult<TagDomainAggregate> findPage(int page, int size, String keyword,
            TagCategoryIdDomainValueObj categoryId, Boolean selfOnly, String operatorId, Set<String> blackCategoryIds,
            Set<String> whiteCategoryIds, Set<String> blackTagIds, Set<String> whiteTagIds) {
        Page<TagInfraDataObj> mpPage = new Page<>(page, size);
        QueryWrapper<TagInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("name", keyword);
        }
        if (categoryId != null) {
            // 获取指定类别及其所有后代类别的 ID 集合（包含自身），用于查询关联标签
            Set<String> categoryIds = tagCategoryMapper.selectDescendantCategoryIds(categoryId.getValue());
            wrapper.inSql("id", String.format(REL_TAG_SUBQUERY, quoteAll(categoryIds)));
        }
        applyScope(wrapper, selfOnly, operatorId, blackCategoryIds, whiteCategoryIds, blackTagIds, whiteTagIds);
        wrapper.orderByAsc("created_at");
        mpPage = mapper.selectPage(mpPage, wrapper);
        List<TagDomainAggregate> records = toDomainsWithCategories(mpPage.getRecords()).stream()
                .sorted(Comparator.comparing(TagDomainAggregate::getName)).toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

    @Override
    public List<TagDomainAggregate> findByIds(List<TagIdDomainValueObj> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<String> idValues = ids.stream().map(TagIdDomainValueObj::getValue).toList();
        QueryWrapper<TagInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.in("id", idValues);
        wrapper.eq("deleted", Boolean.FALSE);
        return toDomainsWithCategories(mapper.selectList(wrapper));
    }

}
