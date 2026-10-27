package com.drizzlepal.domains.tag.application.admin;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tag.application.admin.command.CreateTagCommand;
import com.drizzlepal.domains.tag.application.admin.command.MergeTagCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCommand;
import com.drizzlepal.domains.tag.application.admin.result.TagResult;
import com.drizzlepal.domains.tag.application.authorization.TagAuthorizationPort;
import com.drizzlepal.domains.tag.application.authorization.TagDataScopeResult;
import com.drizzlepal.domains.tag.application.port.TagReferencePort;
import com.drizzlepal.domains.tag.domain.exception.TagAliasDuplicateException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotFoundException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotProvidedException;
import com.drizzlepal.domains.tag.domain.exception.TagNameDuplicateException;
import com.drizzlepal.domains.tag.domain.exception.TagNotFoundException;
import com.drizzlepal.domains.tag.domain.exception.TagReferencedException;
import com.drizzlepal.domains.tag.domain.exception.TagSlugDuplicateException;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;
import com.drizzlepal.domains.tag.domain.port.TagCachePort;
import com.drizzlepal.domains.tag.domain.repository.TagRepository;

public class TagAdminServiceImpl extends AbstractApplicationService implements TagAdminService {

    private static final String RESOURCE_CREATE = "api.admin.tags.create";

    private static final String RESOURCE_UPDATE = "api.admin.tags.update";

    private static final String RESOURCE_DELETE = "api.admin.tags.delete";

    private static final String RESOURCE_DETAIL = "api.admin.tags.detail";

    private static final String RESOURCE_PAGE = "api.admin.tags.page";

    private static final String RESOURCE_ALL = "api.admin.tags.all";

    private static final String BUTTON_BUILTIN_DELETE = "button.admin.builtin.delete";

    private final TagRepository tagRepository;

    private final TagCategoryRepository tagCategoryRepository;

    private final TagCachePort tagCachePort;

    private final DomainLogger domainLogger;

    private final TagAuthorizationPort tagAuthorizationPort;

    private final TagReferencePort tagReferencePort;

    /**
     * 构造标签管理服务。
     *
     * @param tagRepository         标签仓储
     * @param tagCategoryRepository 标签类别仓储
     * @param tagQuery              标签查询
     * @param tagCachePort          标签缓存失效端口
     * @param domainLogger          领域日志
     * @param tagAuthorizationPort  标签授权端口
     * @param tagReferencePort      标签跨域引用端口
     */
    public TagAdminServiceImpl(TagRepository tagRepository, TagCategoryRepository tagCategoryRepository,
            TagCachePort tagCachePort, DomainLogger domainLogger, TagAuthorizationPort tagAuthorizationPort,
            TagReferencePort tagReferencePort) {
        this.tagRepository = tagRepository;
        this.tagCategoryRepository = tagCategoryRepository;
        this.tagCachePort = tagCachePort;
        this.domainLogger = domainLogger;
        this.tagAuthorizationPort = tagAuthorizationPort;
        this.tagReferencePort = tagReferencePort;
    }

    @Override
    public TagResult create(CreateTagCommand command, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_CREATE);
        Set<TagCategoryId> categoryIds = resolveCategoryIds(command.getCategoryIds());
        categoryIds.forEach(categoryId -> {
            TagCategory category = ensureCategoryExists(categoryId);
            tagAuthorizationPort.ensureTagCategoryInScope(operatorId, categoryId.getValue(), category.getCreatedBy(),
                    RESOURCE_CREATE);
        });
        ensureNameUnique(null, command.getName());
        ensureSlugUnique(null, command.getSlug());
        Set<String> aliases = resolveAliases(null, command.getAliases());
        Tag tag = new Tag(new TagId(UUID.randomUUID().toString()), command.getName(), blankToNull(command.getSlug()),
                command.getColor(), command.getDescription(), categoryIds);
        tag.replaceAliases(aliases);
        tag.setCreatedBy(operatorId);
        tag = tagRepository.save(tag);
        tagCachePort.evictAll();
        domainLogger.operation("创建标签 tagId={} name={} slug={} categoryIds={} aliasCount={}", tag.getId().getValue(),
                tag.getName(), tag.getSlug(), categoryIds.size(), aliases.size());
        return toResult(tag);
    }

    @Override
    public TagResult update(UpdateTagCommand command, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_UPDATE);
        TagId tagId = new TagId(command.getId());
        Set<TagCategoryId> categoryIds = resolveCategoryIds(command.getCategoryIds());
        Tag tag = tagRepository.findById(tagId).orElseThrow(() -> new TagNotFoundException(command.getId()));
        tagAuthorizationPort.ensureTagInScope(operatorId, tagId.getValue(), toCategoryIdValues(tag.getCategoryIds()),
                tag.getCreatedBy(), RESOURCE_UPDATE);
        categoryIds.forEach(categoryId -> {
            TagCategory category = ensureCategoryExists(categoryId);
            tagAuthorizationPort.ensureTagCategoryInScope(operatorId, categoryId.getValue(), category.getCreatedBy(),
                    RESOURCE_UPDATE);
        });
        ensureNameUnique(tagId, command.getName());
        ensureSlugUnique(tagId, command.getSlug());
        Set<String> aliases = resolveAliases(tagId, command.getAliases());
        tag.rename(command.getName());
        tag.changeSlug(blankToNull(command.getSlug()));
        tag.recolor(command.getColor());
        tag.changeDescription(command.getDescription());
        tag.replaceCategories(categoryIds);
        tag.replaceAliases(aliases);
        tag = tagRepository.save(tag);
        tagCachePort.evictAll();
        domainLogger.operation("更新标签 tagId={} name={} slug={} categoryIds={} aliasCount={}", tag.getId().getValue(),
                tag.getName(), tag.getSlug(), categoryIds.size(), aliases.size());
        return toResult(tag);
    }

    @Override
    public TagResult findById(String id, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_DETAIL);
        return tagRepository.findById(new TagId(id)).map(tag -> {
            tagAuthorizationPort.ensureTagInScope(operatorId, tag.getId().getValue(),
                    toCategoryIdValues(tag.getCategoryIds()), tag.getCreatedBy(), RESOURCE_DETAIL);
            return toResult(tag);
        }).get();
    }

    @Override
    public List<TagResult> findByIds(List<String> ids, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_ALL);
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        TagDataScopeResult scope = tagAuthorizationPort.resolveDataScope(operatorId, RESOURCE_ALL);
        return tagRepository.findByIds(ids.stream().map(TagId::new).toList()).stream().filter(tag -> scope
                .allowsTag(tag.getId().getValue(), toCategoryIdValues(tag.getCategoryIds()), tag.getCreatedBy()))
                .map(this::toResult).toList();
    }

    /**
     * 跨域标签元数据读取：按 id 批量返回标签名称/颜色/类别等展示信息， 不做操作者授权与数据范围过滤——调用方已在自己的聚合层判定读权
     * （例如内容域匿名公开列表按 api.content.public.read 授权）。
     */
    @Override
    public List<TagResult> findMetadataByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return tagRepository.findByIds(ids.stream().map(TagId::new).toList()).stream().map(this::toResult).toList();
    }

    @Override
    public PageResult<TagResult> page(Pageable pageable, String keyword, String categoryId, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_PAGE);
        TagDataScopeResult scope = tagAuthorizationPort.resolveDataScope(operatorId, RESOURCE_PAGE);
        TagCategoryId tagCategoryId = categoryId == null || categoryId.isBlank() ? null : new TagCategoryId(categoryId);
        PageResult<Tag> tagPage;
        if (scope == null) {
            tagPage = tagRepository.findPage(pageable.getPage(), pageable.getSize(), keyword, tagCategoryId, null, null,
                    null, null, null, null);
        } else {
            tagPage = tagRepository.findPage(pageable.getPage(), pageable.getSize(), keyword, tagCategoryId,
                    scope.isSelfOnly(), scope.getOperatorId(), scope.getCategoryWhitelist(),
                    scope.getCategoryBlacklist(), scope.getTagWhitelist(), scope.getTagBlacklist());
        }
        return new PageResult<>(tagPage.getRecords().stream().map(this::toResult).toList(), tagPage.getTotal(),
                tagPage.getPage(), tagPage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_DELETE);
        TagId tagId = new TagId(id);
        Tag tag = tagRepository.findById(tagId).orElseThrow(() -> new TagNotFoundException(id));
        tagAuthorizationPort.ensureTagInScope(operatorId, tagId.getValue(), toCategoryIdValues(tag.getCategoryIds()),
                tag.getCreatedBy(), RESOURCE_DELETE);
        tag.assertDeletable(tagAuthorizationPort.isResourceGranted(operatorId, BUTTON_BUILTIN_DELETE));
        long references = tagReferencePort.count(tagId.getValue());
        if (references > 0) {
            throw new TagReferencedException(id, references);
        }
        tagRepository.deleteById(tagId);
        tagCachePort.evictAll();
        domainLogger.operation("删除标签 tagId={}", tagId.getValue());
    }

    @Override
    public TagResult merge(MergeTagCommand command, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_UPDATE);
        TagId sourceId = new TagId(command.getSourceId());
        TagId targetId = new TagId(command.getTargetId());
        Tag source = tagRepository.findById(sourceId)
                .orElseThrow(() -> new TagNotFoundException(command.getSourceId()));
        Tag target = tagRepository.findById(targetId)
                .orElseThrow(() -> new TagNotFoundException(command.getTargetId()));
        source.assertMergeableInto(target);
        tagAuthorizationPort.ensureTagInScope(operatorId, sourceId.getValue(),
                toCategoryIdValues(source.getCategoryIds()), source.getCreatedBy(), RESOURCE_UPDATE);
        tagAuthorizationPort.ensureTagInScope(operatorId, targetId.getValue(),
                toCategoryIdValues(target.getCategoryIds()), target.getCreatedBy(), RESOURCE_UPDATE);
        ensureNameUniqueAfterMerge(target, source);
        long remapped = tagReferencePort.remap(sourceId.getValue(), targetId.getValue());
        target.absorb(source);
        target = tagRepository.save(target);
        tagRepository.deleteById(sourceId);
        tagCachePort.evictAll();
        domainLogger.operation("合并标签 sourceId={} targetId={} remapped={}", sourceId.getValue(), targetId.getValue(),
                remapped);
        return toResult(target);
    }

    private void ensureNameUniqueAfterMerge(Tag target, Tag source) {
        // 合并时源标签的名称/别名会消失，仅需检查目标名称不会与既有其他标签冲突
        if (tagRepository.existsByNameAndIdNot(target.getName(), target.getId())) {
            throw new TagNameDuplicateException(target.getName());
        }
        if (source.getSlug() != null && !source.getSlug().isBlank()
                && tagRepository.existsBySlugAndIdNot(source.getSlug(), target.getId())) {
            throw new TagSlugDuplicateException(source.getSlug());
        }
    }

    private Set<String> resolveAliases(TagId tagId, List<String> aliases) {
        if (aliases == null || aliases.isEmpty()) {
            return Set.of();
        }
        List<String> trimmed = aliases.stream().filter(value -> value != null && !value.isBlank()).map(String::trim)
                .toList();
        Set<String> resolved = new LinkedHashSet<>(trimmed);
        if (resolved.size() != trimmed.size()) {
            trimmed.stream().filter(alias -> Collections.frequency(trimmed, alias) > 1).findFirst()
                    .ifPresent(duplicate -> {
                        throw new TagAliasDuplicateException(duplicate);
                    });
        }
        resolved.forEach(alias -> {
            if (tagRepository.existsByAliasAndIdNot(alias, tagId)) {
                throw new TagAliasDuplicateException(alias);
            }
        });
        return resolved;
    }

    private void ensureNameUnique(TagId id, String name) {
        if (tagRepository.existsByNameAndIdNot(name, id)) {
            throw new TagNameDuplicateException(name);
        }
    }

    private void ensureSlugUnique(TagId id, String slug) {
        if (slug == null || slug.isBlank()) {
            return;
        }
        if (tagRepository.existsBySlugAndIdNot(slug, id)) {
            throw new TagSlugDuplicateException(slug);
        }
    }

    private TagCategory ensureCategoryExists(TagCategoryId categoryId) {
        return tagCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new TagCategoryNotFoundException(categoryId.getValue()));
    }

    private Set<TagCategoryId> resolveCategoryIds(List<String> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            throw new TagCategoryNotProvidedException();
        }
        Set<TagCategoryId> resolved = categoryIds.stream().filter(value -> value != null && !value.isBlank())
                .map(TagCategoryId::new).collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        if (resolved.isEmpty()) {
            throw new TagCategoryNotProvidedException();
        }
        return resolved;
    }

    private List<String> toCategoryIdValues(Set<TagCategoryId> categoryIds) {
        return categoryIds.stream().map(TagCategoryId::getValue).toList();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private TagResult toResult(Tag tag) {
        return new TagResult(tag.getId().getValue(), tag.getName(), tag.getSlug(),
                toCategoryIdValues(tag.getCategoryIds()), tag.getColor(), tag.getDescription(),
                List.copyOf(tag.getAliases()), tag.getUsageCount(), tag.getCreatedBy(), tag.getUpdatedBy(),
                tag.getCreatedAt(), tag.getUpdatedAt(), tag.isBuiltIn());
    }

}
