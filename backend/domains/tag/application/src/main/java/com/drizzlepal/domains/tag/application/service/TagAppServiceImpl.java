package com.drizzlepal.domains.tag.application.service;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tag.application.dto.CreateTagAppDto;
import com.drizzlepal.domains.tag.application.dto.MergeTagAppDto;
import com.drizzlepal.domains.tag.application.dto.TagDataScopeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagAppDto;
import com.drizzlepal.domains.tag.application.dto.UpdateTagAppDto;
import com.drizzlepal.domains.tag.application.port.TagAuthorizationAppPort;
import com.drizzlepal.domains.tag.application.port.TagReferenceAppPort;
import com.drizzlepal.domains.tag.domain.exception.TagAliasDuplicateExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotFoundExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotProvidedExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagColorDuplicateExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagColorRequiredExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagNameDuplicateExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagNotFoundExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagReferencedExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagSlugDuplicateExceptionDomainException;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepositoryDomainRepository;
import com.drizzlepal.domains.tag.domain.port.TagCachePortDomainPort;
import com.drizzlepal.domains.tag.domain.repository.TagRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.port.BuiltInEntityDeleteGuardAppPort;

public class TagAppServiceImpl implements TagAppService {

    /** 创建标签资源权限编码。 */
    private static final String RESOURCE_CREATE = "api.admin.tags.create";

    /** 更新标签资源权限编码。 */
    private static final String RESOURCE_UPDATE = "api.admin.tags.update";

    /** 删除标签资源权限编码。 */
    private static final String RESOURCE_DELETE = "api.admin.tags.delete";

    /** 标签详情资源权限编码。 */
    private static final String RESOURCE_DETAIL = "api.admin.tags.detail";

    /** 标签分页资源权限编码。 */
    private static final String RESOURCE_PAGE = "api.admin.tags.page";

    /** 标签全量资源权限编码。 */
    private static final String RESOURCE_ALL = "api.admin.tags.all";

    /** 标签仓储。 */
    private final TagRepositoryDomainRepository tagRepository;

    /** 标签类别仓储。 */
    private final TagCategoryRepositoryDomainRepository tagCategoryRepository;

    /** 标签缓存端口。 */
    private final TagCachePortDomainPort tagCachePort;

    /** 领域日志。 */
    private final DomainLogger domainLogger;

    /** 标签授权端口。 */
    private final TagAuthorizationAppPort tagAuthorizationPort;

    /** 内置实体删除守卫。 */
    private final BuiltInEntityDeleteGuardAppPort builtInEntityDeleteGuard;

    /** 标签跨域引用端口。 */
    private final TagReferenceAppPort tagReferencePort;

    /**
     * 构造标签管理服务。
     *
     * @param tagRepository              标签仓储
     * @param tagCategoryRepository      标签类别仓储
     * @param tagCachePort               标签缓存失效端口
     * @param domainLogger               领域日志
     * @param tagAuthorizationPort       标签授权端口
     * @param builtInEntityDeleteGuard   内置实体删除守卫
     * @param tagReferencePort           标签跨域引用端口
     */
    public TagAppServiceImpl(TagRepositoryDomainRepository tagRepository,
            TagCategoryRepositoryDomainRepository tagCategoryRepository, TagCachePortDomainPort tagCachePort,
            DomainLogger domainLogger, TagAuthorizationAppPort tagAuthorizationPort,
            BuiltInEntityDeleteGuardAppPort builtInEntityDeleteGuard, TagReferenceAppPort tagReferencePort) {
        this.tagRepository = tagRepository;
        this.tagCategoryRepository = tagCategoryRepository;
        this.tagCachePort = tagCachePort;
        this.domainLogger = domainLogger;
        this.tagAuthorizationPort = tagAuthorizationPort;
        this.builtInEntityDeleteGuard = builtInEntityDeleteGuard;
        this.tagReferencePort = tagReferencePort;
    }

    @Override
    public TagAppDto create(CreateTagAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        Set<TagCategoryIdDomainValueObj> categoryIds = resolveCategoryIds(command.getCategoryIds());
        categoryIds.forEach(categoryId -> {
            TagCategoryDomainAggregate category = ensureCategoryExists(categoryId);
            tagAuthorizationPort.ensureTagCategoryInScope(operatorId, categoryId.getValue(), category.getCreatedBy(),
                    RESOURCE_CREATE);
        });
        ensureNameUnique(null, command.getName());
        ensureSlugUnique(null, command.getSlug());
        ensureColorUnique(null, command.getColor());
        Set<String> aliases = resolveAliases(null, command.getAliases());
        TagDomainAggregate tag = new TagDomainAggregate(new TagIdDomainValueObj(UUID.randomUUID().toString()),
                command.getName(), blankToNull(command.getSlug()), command.getColor(), command.getDescription(),
                categoryIds);
        tag.replaceAliases(aliases);
        tag.setCreatedBy(operatorId);
        tag = tagRepository.save(tag);
        tagCachePort.evictAll();
        domainLogger.trace(start, "创建标签", Map.of("tagId", tag.getId().getValue(), "name", tag.getName(), "slug",
                String.valueOf(tag.getSlug()), "categoryIds", categoryIds.size(), "aliasCount", aliases.size()));
        return toResult(tag);
    }

    @Override
    public TagAppDto update(UpdateTagAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        TagIdDomainValueObj tagId = new TagIdDomainValueObj(command.getId());
        Set<TagCategoryIdDomainValueObj> categoryIds = resolveCategoryIds(command.getCategoryIds());
        TagDomainAggregate tag = tagRepository.findById(tagId)
                .orElseThrow(() -> new TagNotFoundExceptionDomainException(command.getId()));
        tagAuthorizationPort.ensureTagInScope(operatorId, tagId.getValue(), toCategoryIdValues(tag.getCategoryIds()),
                tag.getCreatedBy(), RESOURCE_UPDATE);
        categoryIds.forEach(categoryId -> {
            TagCategoryDomainAggregate category = ensureCategoryExists(categoryId);
            tagAuthorizationPort.ensureTagCategoryInScope(operatorId, categoryId.getValue(), category.getCreatedBy(),
                    RESOURCE_UPDATE);
        });
        ensureNameUnique(tagId, command.getName());
        ensureSlugUnique(tagId, command.getSlug());
        ensureColorUnique(tagId, command.getColor());
        Set<String> aliases = resolveAliases(tagId, command.getAliases());
        tag.rename(command.getName());
        tag.changeSlug(blankToNull(command.getSlug()));
        tag.recolor(command.getColor());
        tag.changeDescription(command.getDescription());
        tag.replaceCategories(categoryIds);
        tag.replaceAliases(aliases);
        tag = tagRepository.save(tag);
        tagCachePort.evictAll();
        domainLogger.trace(start, "更新标签", Map.of("tagId", tag.getId().getValue(), "name", tag.getName(), "slug",
                String.valueOf(tag.getSlug()), "categoryIds", categoryIds.size(), "aliasCount", aliases.size()));
        return toResult(tag);
    }

    @Override
    public TagAppDto findById(String id, String operatorId) {
        return tagRepository.findById(new TagIdDomainValueObj(id)).map(tag -> {
            tagAuthorizationPort.ensureTagInScope(operatorId, tag.getId().getValue(),
                    toCategoryIdValues(tag.getCategoryIds()), tag.getCreatedBy(), RESOURCE_DETAIL);
            return toResult(tag);
        }).get();
    }

    @Override
    public List<TagAppDto> findByIds(List<String> ids, String operatorId) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        TagDataScopeAppDto scope = tagAuthorizationPort.resolveDataScope(operatorId, RESOURCE_ALL);
        return tagRepository.findByIds(ids.stream().map(TagIdDomainValueObj::new).toList()).stream().filter(tag -> scope
                .allowsTag(tag.getId().getValue(), toCategoryIdValues(tag.getCategoryIds()), tag.getCreatedBy()))
                .map(this::toResult).toList();
    }

    /**
     * 跨域标签元数据读取：按 id 批量返回标签名称/颜色/类别等展示信息， 不做操作者授权与数据范围过滤——调用方已在自己的聚合层判定读权
     * （例如内容域匿名公开列表按 api.content.public.read 授权）。
     */
    @Override
    public List<TagAppDto> findMetadataByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return tagRepository.findByIds(ids.stream().map(TagIdDomainValueObj::new).toList()).stream().map(this::toResult)
                .toList();
    }

    @Override
    public PageResult<TagAppDto> page(Pageable pageable, String keyword, String categoryId, String operatorId) {
        TagDataScopeAppDto scope = tagAuthorizationPort.resolveDataScope(operatorId, RESOURCE_PAGE);
        TagCategoryIdDomainValueObj tagCategoryId = categoryId == null || categoryId.isBlank() ? null
                : new TagCategoryIdDomainValueObj(categoryId);
        PageResult<TagDomainAggregate> tagPage;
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
        long start = System.currentTimeMillis();
        TagIdDomainValueObj tagId = new TagIdDomainValueObj(id);
        TagDomainAggregate tag = tagRepository.findById(tagId)
                .orElseThrow(() -> new TagNotFoundExceptionDomainException(id));
        tagAuthorizationPort.ensureTagInScope(operatorId, tagId.getValue(), toCategoryIdValues(tag.getCategoryIds()),
                tag.getCreatedBy(), RESOURCE_DELETE);
        if (tag.isBuiltIn()) {
            builtInEntityDeleteGuard.checkAccess();
        }
        tag.assertDeletable(true);
        long references = tagReferencePort.count(tagId.getValue());
        if (references > 0) {
            throw new TagReferencedExceptionDomainException(id, references);
        }
        tagRepository.deleteById(tagId);
        tagCachePort.evictAll();
        domainLogger.trace(start, "删除标签", Map.of("tagId", tagId.getValue()));
    }

    @Override
    public TagAppDto merge(MergeTagAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        TagIdDomainValueObj sourceId = new TagIdDomainValueObj(command.getSourceId());
        TagIdDomainValueObj targetId = new TagIdDomainValueObj(command.getTargetId());
        TagDomainAggregate source = tagRepository.findById(sourceId)
                .orElseThrow(() -> new TagNotFoundExceptionDomainException(command.getSourceId()));
        TagDomainAggregate target = tagRepository.findById(targetId)
                .orElseThrow(() -> new TagNotFoundExceptionDomainException(command.getTargetId()));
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
        domainLogger.trace(start, "合并标签",
                Map.of("sourceId", sourceId.getValue(), "targetId", targetId.getValue(), "remapped", remapped));
        return toResult(target);
    }

    @Override
    public int recalcUsageCounts(String operatorId) {
        long start = System.currentTimeMillis();
        List<TagDomainAggregate> tags = tagRepository.findAll();
        int corrected = 0;
        for (TagDomainAggregate tag : tags) {
            long references = tagReferencePort.count(tag.getId().getValue());
            int actual = (int) Math.min(references, Integer.MAX_VALUE);
            if (tag.getUsageCount() != actual) {
                tagRepository.updateUsageCount(tag.getId(), actual);
                corrected++;
            }
        }
        tagCachePort.evictAll();
        domainLogger.trace(start, "重算标签使用次数",
                Map.of("total", tags.size(), "corrected", corrected, "operatorId", String.valueOf(operatorId)));
        return corrected;
    }

    private void ensureNameUniqueAfterMerge(TagDomainAggregate target, TagDomainAggregate source) {
        // 合并后保留目标标签，源标签会被删除；仅需检查目标标签的名称与 slug 不与既有其他标签冲突
        if (tagRepository.existsByNameAndIdNot(target.getName(), target.getId())) {
            throw new TagNameDuplicateExceptionDomainException(target.getName());
        }
        if (target.getSlug() != null && !target.getSlug().isBlank()
                && tagRepository.existsBySlugAndIdNot(target.getSlug(), target.getId())) {
            throw new TagSlugDuplicateExceptionDomainException(target.getSlug());
        }
    }

    private Set<String> resolveAliases(TagIdDomainValueObj tagId, List<String> aliases) {
        if (aliases == null || aliases.isEmpty()) {
            return Set.of();
        }
        List<String> trimmed = aliases.stream().filter(value -> value != null && !value.isBlank()).map(String::trim)
                .toList();
        Set<String> resolved = new LinkedHashSet<>(trimmed);
        if (resolved.size() != trimmed.size()) {
            trimmed.stream().filter(alias -> Collections.frequency(trimmed, alias) > 1).findFirst()
                    .ifPresent(duplicate -> {
                        throw new TagAliasDuplicateExceptionDomainException(duplicate);
                    });
        }
        resolved.forEach(alias -> {
            if (tagRepository.existsByAliasAndIdNot(alias, tagId)) {
                throw new TagAliasDuplicateExceptionDomainException(alias);
            }
        });
        return resolved;
    }

    private void ensureNameUnique(TagIdDomainValueObj id, String name) {
        if (tagRepository.existsByNameAndIdNot(name, id)) {
            throw new TagNameDuplicateExceptionDomainException(name);
        }
    }

    private void ensureSlugUnique(TagIdDomainValueObj id, String slug) {
        if (slug == null || slug.isBlank()) {
            return;
        }
        if (tagRepository.existsBySlugAndIdNot(slug, id)) {
            throw new TagSlugDuplicateExceptionDomainException(slug);
        }
    }

    private void ensureColorUnique(TagIdDomainValueObj id, String color) {
        if (color == null || color.isBlank()) {
            throw new TagColorRequiredExceptionDomainException();
        }
        String normalized = normalizeColor(color);
        boolean conflict = tagRepository.findColorsByIdNot(id).stream()
                .map(TagAppServiceImpl::normalizeColor).anyMatch(normalized::equals);
        if (conflict) {
            throw new TagColorDuplicateExceptionDomainException(color);
        }
    }

    /**
     * 归一化颜色值用于比较：十六进制与 rgb/rgba 统一转为小写 8 位十六进制（不透明时省略 alpha）。
     */
    private static String normalizeColor(String color) {
        String trimmed = color == null ? "" : color.trim().toLowerCase();
        if (trimmed.startsWith("#")) {
            String hex = trimmed.substring(1);
            if (hex.matches("[0-9a-f]{3}") || hex.matches("[0-9a-f]{4}")) {
                StringBuilder expanded = new StringBuilder();
                for (char c : hex.toCharArray()) {
                    expanded.append(c).append(c);
                }
                hex = expanded.toString();
            }
            if (hex.matches("[0-9a-f]{6}")) {
                return "#" + hex;
            }
            if (hex.matches("[0-9a-f]{8}")) {
                return hex.endsWith("ff") ? "#" + hex.substring(0, 6) : "#" + hex;
            }
            return trimmed;
        }
        java.util.regex.Matcher rgb = java.util.regex.Pattern
                .compile("^rgba?\\(\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})"
                        + "\\s*(?:,\\s*([\\d.]+)\\s*)?\\)$")
                .matcher(trimmed);
        if (rgb.matches()) {
            int r = Math.min(255, Integer.parseInt(rgb.group(1)));
            int g = Math.min(255, Integer.parseInt(rgb.group(2)));
            int b = Math.min(255, Integer.parseInt(rgb.group(3)));
            double alpha = rgb.group(4) == null ? 1d : Double.parseDouble(rgb.group(4));
            String base = String.format("#%02x%02x%02x", r, g, b);
            if (alpha >= 1d) {
                return base;
            }
            int alphaByte = (int) Math.round(Math.max(0d, alpha) * 255);
            return base + String.format("%02x", alphaByte);
        }
        return trimmed;
    }

    private TagCategoryDomainAggregate ensureCategoryExists(TagCategoryIdDomainValueObj categoryId) {
        return tagCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new TagCategoryNotFoundExceptionDomainException(categoryId.getValue()));
    }

    private Set<TagCategoryIdDomainValueObj> resolveCategoryIds(List<String> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            throw new TagCategoryNotProvidedExceptionDomainException();
        }
        Set<TagCategoryIdDomainValueObj> resolved = categoryIds.stream()
                .filter(value -> value != null && !value.isBlank()).map(TagCategoryIdDomainValueObj::new)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        if (resolved.isEmpty()) {
            throw new TagCategoryNotProvidedExceptionDomainException();
        }
        return resolved;
    }

    private List<String> toCategoryIdValues(Set<TagCategoryIdDomainValueObj> categoryIds) {
        return categoryIds.stream().map(TagCategoryIdDomainValueObj::getValue).toList();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private TagAppDto toResult(TagDomainAggregate tag) {
        return new TagAppDto(tag.getId().getValue(), tag.getName(), tag.getSlug(),
                toCategoryIdValues(tag.getCategoryIds()), tag.getColor(), tag.getDescription(),
                List.copyOf(tag.getAliases()), tag.getUsageCount(), tag.getCreatedBy(), tag.getUpdatedBy(),
                tag.getCreatedAt(), tag.getUpdatedAt(), tag.isBuiltIn());
    }

}
