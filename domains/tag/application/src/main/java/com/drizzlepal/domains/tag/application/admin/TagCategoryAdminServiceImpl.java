package com.drizzlepal.domains.tag.application.admin;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.structure.TreeBuilder;
import com.drizzlepal.domains.tag.application.admin.command.CreateTagCategoryCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCategoryCommand;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryResult;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTagTreeNode;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTreeNode;
import com.drizzlepal.domains.tag.application.admin.result.TagResult;
import com.drizzlepal.domains.tag.application.authorization.TagAuthorizationPort;
import com.drizzlepal.domains.tag.application.authorization.TagDataScopeResult;
import com.drizzlepal.domains.tag.application.query.TagCategoryQuery;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryDeleteNotAllowedException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNameDuplicateException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotFoundException;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;
import com.drizzlepal.domains.tag.domain.port.TagCachePort;
import com.drizzlepal.domains.tag.domain.repository.TagRepository;
import com.drizzlepal.domains.tag.domain.service.TagCategoryDomainService;

public class TagCategoryAdminServiceImpl extends AbstractApplicationService implements TagCategoryAdminService {

    private static final String RESOURCE_CREATE = "api.admin.tag-categories.create";

    private static final String RESOURCE_UPDATE = "api.admin.tag-categories.update";

    private static final String RESOURCE_DELETE = "api.admin.tag-categories.delete";

    private static final String RESOURCE_DETAIL = "api.admin.tag-categories.detail";

    private static final String RESOURCE_PAGE = "api.admin.tag-categories.page";

    private static final String RESOURCE_TREE = "api.admin.tag-categories.tree";

    private static final String BUTTON_BUILTIN_DELETE = "button.admin.builtin.delete";

    private final TagCategoryRepository tagCategoryRepository;

    private final TagRepository tagRepository;

    private final TagCategoryDomainService tagCategoryDomainService;

    private final TagCategoryQuery tagCategoryQuery;

    private final TagCachePort tagCachePort;

    private final DomainLogger domainLogger;

    private final TagAuthorizationPort tagAuthorizationPort;

    /**
     * 构造标签类别管理服务。
     *
     * @param tagCategoryRepository
     *        标签类别仓储
     * @param tagRepository
     *        标签仓储
     * @param tagCategoryDomainService
     *        标签类别领域服务
     * @param tagCategoryQuery
     *        标签类别查询
     * @param tagCachePort
     *        标签缓存失效端口
     * @param domainLogger
     *        领域日志
     * @param tagAuthorizationPort
     *        标签授权端口
     */
    public TagCategoryAdminServiceImpl(TagCategoryRepository tagCategoryRepository, TagRepository tagRepository,
            TagCategoryDomainService tagCategoryDomainService, TagCategoryQuery tagCategoryQuery,
            TagCachePort tagCachePort, DomainLogger domainLogger,
            TagAuthorizationPort tagAuthorizationPort) {
        this.tagCategoryRepository = tagCategoryRepository;
        this.tagRepository = tagRepository;
        this.tagCategoryDomainService = tagCategoryDomainService;
        this.tagCategoryQuery = tagCategoryQuery;
        this.tagCachePort = tagCachePort;
        this.domainLogger = domainLogger;
        this.tagAuthorizationPort = tagAuthorizationPort;
    }

    @Override
    public TagCategoryResult create(CreateTagCategoryCommand command, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_CREATE);
        ensureNameUnique(null, command.getName());
        TagCategoryId id = new TagCategoryId(UUID.randomUUID().toString());
        TagCategoryId parentId = toTagCategoryId(blankToNull(command.getParentId()));
        tagCategoryDomainService.validateParent(id, parentId);
        if (parentId != null) {
            TagCategory parent = tagCategoryRepository.findById(parentId)
                    .orElseThrow(() -> new TagCategoryNotFoundException(parentId.getValue()));
            tagAuthorizationPort.ensureTagCategoryInScope(operatorId, parentId.getValue(), parent.getCreatedBy(),
                    RESOURCE_CREATE);
        }
        TagCategory category = new TagCategory(id, command.getName(), parentId, command.getSort(),
                command.getDescription());
        category.setCreatedBy(operatorId);
        category = tagCategoryRepository.save(category);
        tagCachePort.evictAll();
        domainLogger.operation("创建标签类别 categoryId={} name={} parentId={}", category.getId().getValue(),
                category.getName(), parentId == null ? null : parentId.getValue());
        return toResult(category);
    }

    @Override
    public TagCategoryResult update(UpdateTagCategoryCommand command, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_UPDATE);
        TagCategoryId id = new TagCategoryId(command.getId());
        TagCategoryId parentId = toTagCategoryId(blankToNull(command.getParentId()));
        TagCategory category = tagCategoryRepository.findById(id)
                .orElseThrow(() -> new TagCategoryNotFoundException(command.getId()));
        tagAuthorizationPort.ensureTagCategoryInScope(operatorId, id.getValue(), category.getCreatedBy(),
                RESOURCE_UPDATE);
        if (parentId != null) {
            TagCategory parent = tagCategoryRepository.findById(parentId)
                    .orElseThrow(() -> new TagCategoryNotFoundException(parentId.getValue()));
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
        domainLogger.operation("更新标签类别 categoryId={} name={} parentId={}", category.getId().getValue(),
                category.getName(), parentId == null ? null : parentId.getValue());
        return toResult(category);
    }

    @Override
    public TagCategoryResult findById(String id, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_DETAIL);
        TagCategory category = tagCategoryQuery.findById(new TagCategoryId(id));
        tagAuthorizationPort.ensureTagCategoryInScope(operatorId, category.getId().getValue(), category.getCreatedBy(),
                RESOURCE_DETAIL);
        return toResult(category);
    }

    @Override
    public List<TagCategoryTreeNode> findTree(String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_TREE);
        TagDataScopeResult scope = tagAuthorizationPort.resolveDataScope(operatorId, RESOURCE_TREE);
        List<TagCategory> all = sort(tagCategoryRepository.findAll()).stream()
                .filter(category -> scope.allowsTagCategory(category.getId().getValue(), category.getCreatedBy()))
                .toList();
        return buildTree(all, null);
    }

    @Override
    public List<TagCategoryTagTreeNode> findTagTree(String operatorId) {
        return findTagTree(operatorId, null);
    }

    @Override
    public List<TagCategoryTagTreeNode> findTagTree(String operatorId, List<String> categoryIds) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_TREE);
        TagDataScopeResult scope = tagAuthorizationPort.resolveDataScope(operatorId, RESOURCE_TREE);
        List<TagCategory> allCategories = tagCategoryRepository.findAll();
        Set<String> keptCategoryIds = resolveKeptCategoryIds(allCategories, categoryIds);
        List<Tag> allTags = tagRepository.findAll().stream()
                .filter(tag -> scope.allowsTag(tag.getId().getValue(),
                        tag.getCategoryIds().stream().map(TagCategoryId::getValue).toList(), tag.getCreatedBy()))
                .toList();
        // 标签可属于多个类别：在每个所属类别下都挂一份
        Map<String, List<TagResult>> tagsByCategory = allTags.stream()
                .flatMap(tag -> tag.getCategoryIds().stream().map(categoryId -> Map.entry(categoryId.getValue(), tag)))
                .sorted(Map.Entry.comparingByValue(Comparator.comparing(Tag::getName)))
                .collect(Collectors.groupingBy(Map.Entry::getKey,
                        Collectors.mapping(entry -> toTagResult(entry.getValue()), Collectors.toList())));
        List<TagCategory> categories = sort(allCategories).stream()
                .filter(category -> scope.allowsTagCategory(category.getId().getValue(), category.getCreatedBy()))
                .filter(category -> keptCategoryIds == null || keptCategoryIds.contains(category.getId().getValue()))
                .toList();
        return TreeBuilder.build(categories, null, TagCategory::getParentId, TagCategory::getId,
                (category, children) -> new TagCategoryTagTreeNode(category.getId().getValue(), category.getName(),
                        category.getParentId() == null ? null : category.getParentId().getValue(), category.getSort(),
                        category.getDescription(), category.getCreatedBy(), category.getUpdatedBy(),
                        category.getCreatedAt(), category.getUpdatedAt(), category.isBuiltIn(), children,
                        tagsByCategory.getOrDefault(category.getId().getValue(), List.of())));
    }

    /**
     * 计算过滤后需保留的类别 ID 集合：选中类别 + 各自祖先链（保证 TreeBuilder 仍能从根挂接）。
     *
     * @param allCategories
     *        全部类别
     * @param categoryIds
     *        选中的类别 ID 集合；为空返回 null 表示不过滤
     * @return 保留集合，不过滤时为 null
     */
    private Set<String> resolveKeptCategoryIds(List<TagCategory> allCategories, List<String> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return null;
        }
        Map<String, TagCategory> byId = allCategories.stream()
                .collect(Collectors.toMap(category -> category.getId().getValue(), category -> category));
        Set<String> kept = new HashSet<>();
        for (String selected : categoryIds) {
            TagCategory current = byId.get(selected);
            while (current != null && kept.add(current.getId().getValue())) {
                current = current.getParentId() == null ? null : byId.get(current.getParentId().getValue());
            }
        }
        return kept;
    }

    @Override
    public PageResult<TagCategoryResult> page(Pageable pageable, String keyword, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_PAGE);
        TagDataScopeResult scope = tagAuthorizationPort.resolveDataScope(operatorId, RESOURCE_PAGE);
        PageResult<TagCategory> categoryPage = tagCategoryQuery.findPage(pageable.getPage(), pageable.getSize(),
                keyword, scope);
        return new PageResult<>(categoryPage.getRecords().stream().map(this::toResult).toList(),
                categoryPage.getTotal(), categoryPage.getPage(), categoryPage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_DELETE);
        TagCategoryId categoryId = new TagCategoryId(id);
        TagCategory category = tagCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new TagCategoryNotFoundException(id));
        tagAuthorizationPort.ensureTagCategoryInScope(operatorId, categoryId.getValue(), category.getCreatedBy(),
                RESOURCE_DELETE);
        category.assertDeletable(tagAuthorizationPort.isResourceGranted(operatorId, BUTTON_BUILTIN_DELETE));
        boolean hasChildren = tagCategoryRepository.findAll().stream()
                .anyMatch(child -> categoryId.equals(child.getParentId()));
        if (hasChildren) {
            throw new TagCategoryDeleteNotAllowedException("标签类别存在子节点，不能删除");
        }
        if (tagRepository.existsByAnyCategoryId(categoryId)) {
            throw new TagCategoryDeleteNotAllowedException("标签类别下仍有标签，不能删除");
        }
        tagCategoryRepository.deleteById(categoryId);
        tagCachePort.evictAll();
        domainLogger.operation("删除标签类别 categoryId={}", categoryId.getValue());
    }

    private List<TagCategoryTreeNode> buildTree(List<TagCategory> all, TagCategoryId parentId) {
        return TreeBuilder.build(all, parentId, TagCategory::getParentId, TagCategory::getId,
                (category, children) -> new TagCategoryTreeNode(category.getId().getValue(), category.getName(),
                        category.getParentId() == null ? null : category.getParentId().getValue(), category.getSort(),
                        category.getDescription(), category.getCreatedBy(), category.getUpdatedBy(),
                        category.getCreatedAt(), category.getUpdatedAt(), category.isBuiltIn(), children));
    }

    private void ensureNameUnique(TagCategoryId id, String name) {
        if (tagCategoryRepository.existsByNameAndIdNot(name, id)) {
            throw new TagCategoryNameDuplicateException(name);
        }
    }

    private TagCategoryResult toResult(TagCategory category) {
        return new TagCategoryResult(category.getId().getValue(), category.getName(),
                category.getParentId() == null ? null : category.getParentId().getValue(), category.getSort(),
                category.getDescription(), category.getCreatedBy(), category.getUpdatedBy(), category.getCreatedAt(),
                category.getUpdatedAt(), category.isBuiltIn());
    }

    private TagResult toTagResult(Tag tag) {
        return new TagResult(tag.getId().getValue(), tag.getName(), tag.getSlug(),
                tag.getCategoryIds().stream().map(TagCategoryId::getValue).toList(), tag.getColor(),
                tag.getDescription(), List.copyOf(tag.getAliases()), tag.getUsageCount(), tag.getCreatedBy(),
                tag.getUpdatedBy(), tag.getCreatedAt(), tag.getUpdatedAt(), tag.isBuiltIn());
    }

    private List<TagCategory> sort(List<TagCategory> categories) {
        return categories.stream()
                .sorted(Comparator.comparingInt(TagCategory::getSort).thenComparing(TagCategory::getName)).toList();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private TagCategoryId toTagCategoryId(String value) {
        return value == null ? null : new TagCategoryId(value);
    }

}
