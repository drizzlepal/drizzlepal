package com.drizzlepal.domains.tag.application.admin;

import java.util.List;
import java.util.UUID;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.tag.application.admin.command.CreateTagCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCommand;
import com.drizzlepal.domains.tag.application.admin.result.TagResult;
import com.drizzlepal.domains.tag.application.authorization.TagAuthorizationPort;
import com.drizzlepal.domains.tag.application.authorization.TagDataScopeResult;
import com.drizzlepal.domains.tag.application.query.TagQuery;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotFoundException;
import com.drizzlepal.domains.tag.domain.exception.TagNameDuplicateException;
import com.drizzlepal.domains.tag.domain.exception.TagNotFoundException;
import com.drizzlepal.domains.tag.domain.exception.BuiltInEntityProtectedException;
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

    private final TagRepository tagRepository;

    private final TagCategoryRepository tagCategoryRepository;

    private final TagQuery tagQuery;

    private final TagCachePort tagCachePort;

    private final DomainLogger domainLogger;

    private final TagAuthorizationPort tagAuthorizationPort;

    /**
     * 构造标签管理服务。
     *
     * @param tagRepository
     *        标签仓储
     * @param tagCategoryRepository
     *        标签类别仓储
     * @param tagQuery
     *        标签查询
     * @param tagCachePort
     *        标签缓存失效端口
     * @param domainLogger
     *        领域日志
     * @param tagAuthorizationPort
     *        标签授权端口
     */
    public TagAdminServiceImpl(TagRepository tagRepository, TagCategoryRepository tagCategoryRepository,
            TagQuery tagQuery, TagCachePort tagCachePort, DomainLogger domainLogger,
            TagAuthorizationPort tagAuthorizationPort) {
        this.tagRepository = tagRepository;
        this.tagCategoryRepository = tagCategoryRepository;
        this.tagQuery = tagQuery;
        this.tagCachePort = tagCachePort;
        this.domainLogger = domainLogger;
        this.tagAuthorizationPort = tagAuthorizationPort;
    }

    @Override
    public TagResult create(CreateTagCommand command, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_CREATE);
        TagCategoryId categoryId = new TagCategoryId(command.getCategoryId());
        TagCategory category = ensureCategoryExists(categoryId);
        tagAuthorizationPort.ensureTagCategoryInScope(operatorId, categoryId.getValue(), category.getCreatedBy(),
                RESOURCE_CREATE);
        ensureNameUnique(null, command.getName(), categoryId);
        Tag tag = new Tag(new TagId(UUID.randomUUID().toString()), command.getName(), categoryId, command.getColor(),
                command.getDescription());
        tag.setCreatedBy(operatorId);
        tag = tagRepository.save(tag);
        tagCachePort.evictAll();
        domainLogger.operation("创建标签 tagId={} name={} categoryId={}", tag.getId().getValue(), tag.getName(),
                categoryId.getValue());
        return toResult(tag);
    }

    @Override
    public TagResult update(UpdateTagCommand command, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_UPDATE);
        TagId tagId = new TagId(command.getId());
        TagCategoryId categoryId = new TagCategoryId(command.getCategoryId());
        ensureCategoryExists(categoryId);
        Tag tag = tagRepository.findById(tagId).orElseThrow(() -> new TagNotFoundException(command.getId()));
        tagAuthorizationPort.ensureTagInScope(operatorId, tagId.getValue(), tag.getCategoryId().getValue(),
                tag.getCreatedBy(), RESOURCE_UPDATE);
        ensureNameUnique(tagId, command.getName(), categoryId);
        tag.setName(command.getName());
        tag.setCategoryId(categoryId);
        tag.setColor(command.getColor());
        tag.setDescription(command.getDescription());
        tag = tagRepository.save(tag);
        tagCachePort.evictAll();
        domainLogger.operation("更新标签 tagId={} name={} categoryId={}", tag.getId().getValue(), tag.getName(),
                categoryId.getValue());
        return toResult(tag);
    }

    @Override
    public TagResult findById(String id, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_DETAIL);
        Tag tag = tagQuery.findById(new TagId(id));
        tagAuthorizationPort.ensureTagInScope(operatorId, tag.getId().getValue(), tag.getCategoryId().getValue(),
                tag.getCreatedBy(), RESOURCE_DETAIL);
        return toResult(tag);
    }

    @Override
    public List<TagResult> findByIds(List<String> ids, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_ALL);
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        TagDataScopeResult scope = tagAuthorizationPort.resolveDataScope(operatorId, RESOURCE_ALL);
        return tagQuery.findByIds(ids.stream().map(TagId::new).toList()).stream().filter(
                tag -> scope.allowsTag(tag.getId().getValue(), tag.getCategoryId().getValue(), tag.getCreatedBy()))
                .map(this::toResult).toList();
    }

    @Override
    public PageResult<TagResult> page(Pageable pageable, String keyword, String categoryId, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_PAGE);
        TagDataScopeResult scope = tagAuthorizationPort.resolveDataScope(operatorId, RESOURCE_PAGE);
        TagCategoryId tagCategoryId = categoryId == null || categoryId.isBlank() ? null : new TagCategoryId(categoryId);
        PageResult<Tag> tagPage = tagQuery.findPage(pageable.getPage(), pageable.getSize(), keyword, tagCategoryId,
                scope);
        return new PageResult<>(tagPage.getRecords().stream().map(this::toResult).toList(), tagPage.getTotal(),
                tagPage.getPage(), tagPage.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        tagAuthorizationPort.ensureResourceGranted(operatorId, RESOURCE_DELETE);
        TagId tagId = new TagId(id);
        Tag tag = tagRepository.findById(tagId).orElseThrow(() -> new TagNotFoundException(id));
        tagAuthorizationPort.ensureTagInScope(operatorId, tagId.getValue(), tag.getCategoryId().getValue(),
                tag.getCreatedBy(), RESOURCE_DELETE);
        if (tag.isBuiltIn() && !tagAuthorizationPort.isResourceGranted(operatorId, "button.admin.builtin.delete")) {
            throw new BuiltInEntityProtectedException("标签", id);
        }
        tagRepository.deleteById(tagId);
        tagCachePort.evictAll();
        domainLogger.operation("删除标签 tagId={}", tagId.getValue());
    }

    private void ensureNameUnique(TagId id, String name, TagCategoryId categoryId) {
        if (tagRepository.existsByNameAndCategoryIdAndIdNot(name, categoryId, id)) {
            throw new TagNameDuplicateException(name);
        }
    }

    private TagCategory ensureCategoryExists(TagCategoryId categoryId) {
        return tagCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new TagCategoryNotFoundException(categoryId.getValue()));
    }

    private TagResult toResult(Tag tag) {
        return new TagResult(tag.getId().getValue(), tag.getName(), tag.getCategoryId().getValue(), tag.getColor(),
                tag.getDescription(), tag.getCreatedBy(), tag.getUpdatedBy(), tag.getCreatedAt(), tag.getUpdatedAt(),
                tag.isBuiltIn());
    }

}
