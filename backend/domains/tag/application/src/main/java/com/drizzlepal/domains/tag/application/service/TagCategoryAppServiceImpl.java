package com.drizzlepal.domains.tag.application.service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

import com.drizzlepal.domains.common.application.service.TreeBuilder;
import com.drizzlepal.domains.tag.application.dto.CreateTagCategoryAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryTagNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagDataScopeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagAppDto;
import com.drizzlepal.domains.tag.application.dto.UpdateTagCategoryAppDto;
import com.drizzlepal.domains.tag.application.port.TagAuthorizationAppPort;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryDeleteNotAllowedExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNameDuplicateExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotFoundExceptionDomainException;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepositoryDomainRepository;
import com.drizzlepal.domains.tag.domain.port.TagCachePortDomainPort;
import com.drizzlepal.domains.tag.domain.repository.TagRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.port.BuiltInEntityDeleteGuardAppPort;

public class TagCategoryAppServiceImpl implements TagCategoryAppService {

    /** 创建标签类别资源权限编码。 */
    private static final String RESOURCE_CREATE = "api.admin.tag-categories.create";

    /** 更新标签类别资源权限编码。 */
    private static final String RESOURCE_UPDATE = "api.admin.tag-categories.update";

    /** 删除标签类别资源权限编码。 */
    private static final String RESOURCE_DELETE = "api.admin.tag-categories.delete";

    /** 标签类别详情资源权限编码。 */
    private static final String RESOURCE_DETAIL = "api.admin.tag-categories.detail";

    /** 标签类别分页资源权限编码。 */
    private static final String RESOURCE_PAGE = "api.admin.tag-categories.page";

    /** 标签类别树资源权限编码。 */
    private static final String RESOURCE_TREE = "api.admin.tag-categories.tree";

    /** 标签类别仓储。 */
    private final TagCategoryRepositoryDomainRepository tagCategoryRepository;

    /** 标签仓储。 */
    private final TagRepositoryDomainRepository tagRepository;

    /** 标签类别领域服务。 */
    private final TagCategoryDomainAppService tagCategoryDomainService;

    /** 标签缓存端口。 */
    private final TagCachePortDomainPort tagCachePort;

    /** 领域日志。 */
    private final DomainLogger domainLogger;

    /** 标签授权端口。 */
    private final TagAuthorizationAppPort tagAuthorizationPort;

    /** 内置实体删除守卫。 */
    private final BuiltInEntityDeleteGuardAppPort builtInEntityDeleteGuard;

    /**
     * 构造标签类别应用服务。
     *
     * @param tagCategoryRepository        标签类别仓储
     * @param tagRepository                标签仓储
     * @param tagCategoryDomainService     标签类别领域应用服务
     * @param tagCachePort                 标签缓存端口
     * @param domainLogger                 领域日志端口
     * @param tagAuthorizationPort         标签授权端口
     * @param builtInEntityDeleteGuard     内置实体删除守卫
     */
    public TagCategoryAppServiceImpl(TagCategoryRepositoryDomainRepository tagCategoryRepository,
            TagRepositoryDomainRepository tagRepository, TagCategoryDomainAppService tagCategoryDomainService,
            TagCachePortDomainPort tagCachePort, DomainLogger domainLogger,
            TagAuthorizationAppPort tagAuthorizationPort,
            BuiltInEntityDeleteGuardAppPort builtInEntityDeleteGuard) {
        this.tagCategoryRepository = tagCategoryRepository;
        this.tagRepository = tagRepository;
        this.tagCategoryDomainService = tagCategoryDomainService;
        this.tagCachePort = tagCachePort;
        this.domainLogger = domainLogger;
        this.tagAuthorizationPort = tagAuthorizationPort;
        this.builtInEntityDeleteGuard = builtInEntityDeleteGuard;
    }

    @Override
    public TagCategoryAppDto create(CreateTagCategoryAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        ensureNameUnique(null, command.getName());
        TagCategoryIdDomainValueObj id = new TagCategoryIdDomainValueObj(UUID.randomUUID().toString());
        TagCategoryIdDomainValueObj parentId = toTagCategoryId(blankToNull(command.getParentId()));
        tagCategoryDomainService.validateParent(id, parentId);
        if (parentId != null) {
            TagCategoryDomainAggregate parent = tagCategoryRepository.findById(parentId)
                    .orElseThrow(() -> new TagCategoryNotFoundExceptionDomainException(parentId.getValue()));
            tagAuthorizationPort.ensureTagCategoryInScope(operatorId, parentId.getValue(), parent.getCreatedBy(),
                    RESOURCE_CREATE);
        }
        TagCategoryDomainAggregate category = new TagCategoryDomainAggregate(id, command.getName(), parentId,
                command.getSort(), command.getDescription());
        category.setCreatedBy(operatorId);
        category = tagCategoryRepository.save(category);
        tagCachePort.evictAll();
        Map<String, Object> traceMap = new java.util.LinkedHashMap<>(3);
        traceMap.put("categoryId", category.getId().getValue());
        traceMap.put("name", category.getName());
        if (parentId != null) {
            traceMap.put("parentId", parentId.getValue());
        }
        domainLogger.trace(start, "创建标签类别", traceMap);
        return toResult(category);
    }

    @Override
    public TagCategoryAppDto update(UpdateTagCategoryAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        TagCategoryIdDomainValueObj id = new TagCategoryIdDomainValueObj(command.getId());
        TagCategoryIdDomainValueObj parentId = toTagCategoryId(blankToNull(command.getParentId()));
        TagCategoryDomainAggregate category = tagCategoryRepository.findById(id)
                .orElseThrow(() -> new TagCategoryNotFoundExceptionDomainException(command.getId()));
        tagAuthorizationPort.ensureTagCategoryInScope(operatorId, id.getValue(), category.getCreatedBy(),
                RESOURCE_UPDATE);
        if (parentId != null) {
            TagCategoryDomainAggregate parent = tagCategoryRepository.findById(parentId)
                    .orElseThrow(() -> new TagCategoryNotFoundExceptionDomainException(parentId.getValue()));
            tagAuthorizationPort.ensureTagCategoryInScope(operatorId, parentId.getValue(), parent.getCreatedBy(),
                    RESOURCE_UPDATE);
        }
        ensureNameUnique(id, command.getName());
        tagCategoryDomainService.validateParent(id, parentId);
        category.rename(command.getName());
        category.reparent(parentId);
        category.resort(command.getSort());
        category.changeDescription(command.getDescription());
        category = tagCategoryRepository.save(category);
        tagCachePort.evictAll();
        Map<String, Object> traceMap = new java.util.LinkedHashMap<>(3);
        traceMap.put("categoryId", category.getId().getValue());
        traceMap.put("name", category.getName());
        if (parentId != null) {
            traceMap.put("parentId", parentId.getValue());
        }
        domainLogger.trace(start, "更新标签类别", traceMap);
        return toResult(category);
    }

    @Override
    public TagCategoryAppDto findById(String id, String operatorId) {
        return tagCategoryRepository.findById(new TagCategoryIdDomainValueObj(id)).map(category -> {
            tagAuthorizationPort.ensureTagCategoryInScope(operatorId, category.getId().getValue(),
                    category.getCreatedBy(), RESOURCE_DETAIL);
            return toResult(category);
        }).get();
    }

    @Override
    public List<TagCategoryNodeAppDto> findTree(String operatorId) {
        TagDataScopeAppDto scope = tagAuthorizationPort.resolveDataScope(operatorId, RESOURCE_TREE);
        List<TagCategoryDomainAggregate> all = sort(tagCategoryRepository.findAll()).stream()
                .filter(category -> scope.allowsTagCategory(category.getId().getValue(), category.getCreatedBy()))
                .toList();
        return buildTree(all, null);
    }

    @Override
    public List<TagCategoryTagNodeAppDto> findTagTree(String operatorId) {
        return findTagTree(operatorId, null);
    }

    @Override
    public List<TagCategoryTagNodeAppDto> findTagTree(String operatorId, List<String> categoryIds) {
        TagDataScopeAppDto scope = tagAuthorizationPort.resolveDataScope(operatorId, RESOURCE_TREE);
        List<TagCategoryDomainAggregate> allCategories = tagCategoryRepository.findAll();
        Set<String> keptCategoryIds = resolveKeptCategoryIds(allCategories, categoryIds);
        List<TagDomainAggregate> allTags = tagRepository.findAll().stream()
                .filter(tag -> scope.allowsTag(tag.getId().getValue(),
                        tag.getCategoryIds().stream().map(TagCategoryIdDomainValueObj::getValue).toList(),
                        tag.getCreatedBy()))
                .toList();
        // 标签可属于多个类别：在每个所属类别下都挂一份
        Map<String, List<TagAppDto>> tagsByCategory = allTags.stream()
                .flatMap(tag -> tag.getCategoryIds().stream().map(categoryId -> Map.entry(categoryId.getValue(), tag)))
                .sorted(Map.Entry.comparingByValue(Comparator.comparing(TagDomainAggregate::getName)))
                .collect(Collectors.groupingBy(Map.Entry::getKey,
                        Collectors.mapping(entry -> toTagResult(entry.getValue()), Collectors.toList())));
        List<TagCategoryDomainAggregate> categories = sort(allCategories).stream()
                .filter(category -> scope.allowsTagCategory(category.getId().getValue(), category.getCreatedBy()))
                .filter(category -> keptCategoryIds == null || keptCategoryIds.contains(category.getId().getValue()))
                .toList();
        return TreeBuilder.build(categories, null, TagCategoryDomainAggregate::getParentId,
                TagCategoryDomainAggregate::getId,
                (category, children) -> new TagCategoryTagNodeAppDto(category.getId().getValue(), category.getName(),
                        category.getParentId() == null ? null : category.getParentId().getValue(), category.getSort(),
                        category.getDescription(), category.getCreatedBy(), category.getUpdatedBy(),
                        category.getCreatedAt(), category.getUpdatedAt(), category.isBuiltIn(), children,
                        tagsByCategory.getOrDefault(category.getId().getValue(), List.of())));
    }

    /**
     * 计算过滤后需保留的类别 ID 集合：选中类别 + 各自祖先链（保证 TreeBuilder 仍能从根挂接）+ 选中类别的全部后代
     * （保证无标签的子类别也能展示）。
     *
     * @param allCategories 全部类别
     * @param categoryIds   选中的类别 ID 集合；为空返回 null 表示不过滤
     * @return 保留集合，不过滤时为 null
     */
    private Set<String> resolveKeptCategoryIds(List<TagCategoryDomainAggregate> allCategories,
            List<String> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return null;
        }
        Map<String, TagCategoryDomainAggregate> byId = new HashMap<>();
        Map<String, List<TagCategoryDomainAggregate>> childrenByParentId = new HashMap<>();
        for (TagCategoryDomainAggregate category : allCategories) {
            String id = category.getId().getValue();
            byId.put(id, category);
            if (category.getParentId() != null) {
                childrenByParentId.computeIfAbsent(category.getParentId().getValue(), key -> new ArrayList<>())
                        .add(category);
            }
        }
        Set<String> kept = new HashSet<>();
        for (String selected : categoryIds) {
            TagCategoryDomainAggregate current = byId.get(selected);
            while (current != null && kept.add(current.getId().getValue())) {
                current = current.getParentId() == null ? null : byId.get(current.getParentId().getValue());
            }
            if (!byId.containsKey(selected)) {
                continue;
            }
            Deque<String> queue = new ArrayDeque<>();
            queue.add(selected);
            while (!queue.isEmpty()) {
                String parentId = queue.poll();
                for (TagCategoryDomainAggregate child : childrenByParentId.getOrDefault(parentId, List.of())) {
                    String childId = child.getId().getValue();
                    if (kept.add(childId)) {
                        queue.add(childId);
                    }
                }
            }
        }
        return kept;
    }

    @Override
    public PageResult<TagCategoryAppDto> page(Pageable pageable, String keyword, String operatorId) {
        TagDataScopeAppDto scope = tagAuthorizationPort.resolveDataScope(operatorId, RESOURCE_PAGE);
        PageResult<TagCategoryDomainAggregate> categoryPage;
        if (scope != null) {
            categoryPage = tagCategoryRepository.findPage(pageable.getPage(), pageable.getSize(), keyword,
                    scope.isSelfOnly(), scope.getOperatorId(), scope.getCategoryWhitelist(),
                    scope.getCategoryBlacklist());
        } else {
            categoryPage = tagCategoryRepository.findPage(pageable.getPage(), pageable.getSize(), keyword, null, null,
                    null, null);
        }
        return new PageResult<>(categoryPage.getRecords().stream().map(this::toResult).toList(),
                categoryPage.getTotal(), categoryPage.getPage(), categoryPage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        long start = System.currentTimeMillis();
        TagCategoryIdDomainValueObj categoryId = new TagCategoryIdDomainValueObj(id);
        TagCategoryDomainAggregate category = tagCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new TagCategoryNotFoundExceptionDomainException(id));
        tagAuthorizationPort.ensureTagCategoryInScope(operatorId, categoryId.getValue(), category.getCreatedBy(),
                RESOURCE_DELETE);
        if (category.isBuiltIn()) {
            builtInEntityDeleteGuard.checkAccess();
        }
        category.assertDeletable(true);
        boolean hasChildren = tagCategoryRepository.findAll().stream()
                .anyMatch(child -> categoryId.equals(child.getParentId()));
        if (hasChildren) {
            throw new TagCategoryDeleteNotAllowedExceptionDomainException("标签类别存在子节点，不能删除");
        }
        if (tagRepository.existsByAnyCategoryId(categoryId)) {
            throw new TagCategoryDeleteNotAllowedExceptionDomainException("标签类别下仍有标签，不能删除");
        }
        tagCategoryRepository.deleteById(categoryId);
        tagCachePort.evictAll();
        domainLogger.trace(start, "删除标签类别", Map.of("categoryId", categoryId.getValue()));
    }

    private List<TagCategoryNodeAppDto> buildTree(List<TagCategoryDomainAggregate> all,
            TagCategoryIdDomainValueObj parentId) {
        return TreeBuilder.build(all, parentId, TagCategoryDomainAggregate::getParentId,
                TagCategoryDomainAggregate::getId,
                (category, children) -> new TagCategoryNodeAppDto(category.getId().getValue(), category.getName(),
                        category.getParentId() == null ? null : category.getParentId().getValue(), category.getSort(),
                        category.getDescription(), category.getCreatedBy(), category.getUpdatedBy(),
                        category.getCreatedAt(), category.getUpdatedAt(), category.isBuiltIn(), children));
    }

    private void ensureNameUnique(TagCategoryIdDomainValueObj id, String name) {
        if (tagCategoryRepository.existsByNameAndIdNot(name, id)) {
            throw new TagCategoryNameDuplicateExceptionDomainException(name);
        }
    }

    private TagCategoryAppDto toResult(TagCategoryDomainAggregate category) {
        return new TagCategoryAppDto(category.getId().getValue(), category.getName(),
                category.getParentId() == null ? null : category.getParentId().getValue(), category.getSort(),
                category.getDescription(), category.getCreatedBy(), category.getUpdatedBy(), category.getCreatedAt(),
                category.getUpdatedAt(), category.isBuiltIn());
    }

    private TagAppDto toTagResult(TagDomainAggregate tag) {
        return new TagAppDto(tag.getId().getValue(), tag.getName(), tag.getSlug(),
                tag.getCategoryIds().stream().map(TagCategoryIdDomainValueObj::getValue).toList(), tag.getColor(),
                tag.getDescription(), List.copyOf(tag.getAliases()), tag.getUsageCount(), tag.getCreatedBy(),
                tag.getUpdatedBy(), tag.getCreatedAt(), tag.getUpdatedAt(), tag.isBuiltIn());
    }

    private List<TagCategoryDomainAggregate> sort(List<TagCategoryDomainAggregate> categories) {
        return categories.stream().sorted(Comparator.comparingInt(TagCategoryDomainAggregate::getSort)
                .thenComparing(TagCategoryDomainAggregate::getName)).toList();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private TagCategoryIdDomainValueObj toTagCategoryId(String value) {
        return value == null ? null : new TagCategoryIdDomainValueObj(value);
    }

}
