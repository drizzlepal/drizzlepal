package com.drizzlepal.domains.tag.application.admin;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.structure.TreeBuilder;
import com.drizzlepal.domains.tag.application.admin.command.CreateTagCategoryCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCategoryCommand;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryResult;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTagTreeNode;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTreeNode;
import com.drizzlepal.domains.tag.application.admin.result.TagResult;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.tag.application.query.TagCategoryQuery;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryDeleteNotAllowedException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNameDuplicateException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotFoundException;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;
import com.drizzlepal.domains.tag.domain.repository.TagRepository;
import com.drizzlepal.domains.tag.domain.service.TagCategoryDomainService;

public class TagCategoryAdminServiceImpl implements TagCategoryAdminService {

    private final TagCategoryRepository tagCategoryRepository;
    private final TagRepository tagRepository;
    private final TagCategoryDomainService tagCategoryDomainService;
    private final TagCategoryQuery tagCategoryQuery;
    private final DomainLogger domainLogger;

    public TagCategoryAdminServiceImpl(TagCategoryRepository tagCategoryRepository, TagRepository tagRepository,
            TagCategoryDomainService tagCategoryDomainService, TagCategoryQuery tagCategoryQuery,
            DomainLogger domainLogger) {
        this.tagCategoryRepository = tagCategoryRepository;
        this.tagRepository = tagRepository;
        this.tagCategoryDomainService = tagCategoryDomainService;
        this.tagCategoryQuery = tagCategoryQuery;
        this.domainLogger = domainLogger;
    }

    @Override
    public TagCategoryResult create(CreateTagCategoryCommand command) {
        ensureNameUnique(null, command.getName());
        TagCategoryId id = new TagCategoryId(UUID.randomUUID().toString());
        TagCategoryId parentId = toTagCategoryId(blankToNull(command.getParentId()));
        tagCategoryDomainService.validateParent(id, parentId);
        TagCategory category = new TagCategory(id, command.getName(), parentId, command.getSort(),
                command.getDescription());
        category = tagCategoryRepository.save(category);
        domainLogger.operation("创建标签类别 categoryId={} name={} parentId={}", category.getId().getValue(),
                category.getName(), parentId == null ? null : parentId.getValue());
        return toResult(category);
    }

    @Override
    public TagCategoryResult update(UpdateTagCategoryCommand command) {
        TagCategoryId id = new TagCategoryId(command.getId());
        TagCategoryId parentId = toTagCategoryId(blankToNull(command.getParentId()));
        TagCategory category = tagCategoryRepository.findById(id)
                .orElseThrow(() -> new TagCategoryNotFoundException(command.getId()));
        ensureNameUnique(id, command.getName());
        tagCategoryDomainService.validateParent(id, parentId);
        category.setName(command.getName());
        category.setParentId(parentId);
        category.setSort(command.getSort());
        category.setDescription(command.getDescription());
        category = tagCategoryRepository.save(category);
        domainLogger.operation("更新标签类别 categoryId={} name={} parentId={}", category.getId().getValue(),
                category.getName(), parentId == null ? null : parentId.getValue());
        return toResult(category);
    }

    @Override
    public TagCategoryResult findById(String id) {
        return toResult(tagCategoryQuery.findById(new TagCategoryId(id)));
    }

    @Override
    public List<TagCategoryTreeNode> findTree() {
        List<TagCategory> all = sort(tagCategoryRepository.findAll());
        return buildTree(all, null);
    }

    @Override
    public List<TagCategoryTagTreeNode> findTagTree() {
        Map<String, List<TagResult>> tagsByCategory = tagRepository.findAll().stream()
                .sorted(Comparator.comparing(Tag::getName))
                .collect(Collectors.groupingBy(tag -> tag.getCategoryId().getValue(),
                        Collectors.mapping(this::toTagResult, Collectors.toList())));
        return TreeBuilder.build(sort(tagCategoryRepository.findAll()), null, TagCategory::getParentId,
                TagCategory::getId,
                (category, children) -> new TagCategoryTagTreeNode(category.getId().getValue(), category.getName(),
                        category.getParentId() == null ? null : category.getParentId().getValue(), category.getSort(),
                        category.getDescription(), category.getCreatedBy(), category.getUpdatedBy(),
                        category.getCreatedAt(), category.getUpdatedAt(), children,
                        tagsByCategory.getOrDefault(category.getId().getValue(), List.of())));
    }

    @Override
    public PageResult<TagCategoryResult> page(Pageable pageable, String keyword) {
        PageResult<TagCategory> categoryPage = tagCategoryQuery.findPage(pageable.getPage(), pageable.getSize(),
                keyword);
        return new PageResult<>(categoryPage.getRecords().stream().map(this::toResult).toList(),
                categoryPage.getTotal(), categoryPage.getPage(), categoryPage.getSize());
    }

    @Override
    public void delete(String id) {
        TagCategoryId categoryId = new TagCategoryId(id);
        boolean hasChildren = tagCategoryRepository.findAll().stream()
                .anyMatch(category -> categoryId.equals(category.getParentId()));
        if (hasChildren) {
            throw new TagCategoryDeleteNotAllowedException("标签类别存在子节点，不能删除");
        }
        if (!tagRepository.findByCategoryId(categoryId).isEmpty()) {
            throw new TagCategoryDeleteNotAllowedException("标签类别下仍有标签，不能删除");
        }
        tagCategoryRepository.deleteById(categoryId);
        domainLogger.operation("删除标签类别 categoryId={}", categoryId.getValue());
    }

    private List<TagCategoryTreeNode> buildTree(List<TagCategory> all, TagCategoryId parentId) {
        return TreeBuilder.build(all, parentId, TagCategory::getParentId, TagCategory::getId,
                (category, children) -> new TagCategoryTreeNode(category.getId().getValue(), category.getName(),
                        category.getParentId() == null ? null : category.getParentId().getValue(), category.getSort(),
                        category.getDescription(), category.getCreatedBy(), category.getUpdatedBy(),
                        category.getCreatedAt(), category.getUpdatedAt(), children));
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
                category.getUpdatedAt());
    }

    private TagResult toTagResult(Tag tag) {
        return new TagResult(tag.getId().getValue(), tag.getName(), tag.getCategoryId().getValue(), tag.getColor(),
                tag.getDescription(), tag.getCreatedBy(), tag.getUpdatedBy(), tag.getCreatedAt(), tag.getUpdatedAt());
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
