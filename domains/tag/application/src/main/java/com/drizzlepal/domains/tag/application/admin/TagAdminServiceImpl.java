package com.drizzlepal.domains.tag.application.admin;

import java.util.List;
import java.util.UUID;

import com.drizzlepal.domains.tag.application.admin.command.CreateTagCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCommand;
import com.drizzlepal.domains.tag.application.admin.result.TagResult;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.tag.application.query.TagQuery;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotFoundException;
import com.drizzlepal.domains.tag.domain.exception.TagNameDuplicateException;
import com.drizzlepal.domains.tag.domain.exception.TagNotFoundException;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;
import com.drizzlepal.domains.tag.domain.repository.TagRepository;

public class TagAdminServiceImpl implements TagAdminService {

    private final TagRepository tagRepository;
    private final TagCategoryRepository tagCategoryRepository;
    private final TagQuery tagQuery;
    private final DomainLogger domainLogger;

    public TagAdminServiceImpl(TagRepository tagRepository, TagCategoryRepository tagCategoryRepository,
            TagQuery tagQuery, DomainLogger domainLogger) {
        this.tagRepository = tagRepository;
        this.tagCategoryRepository = tagCategoryRepository;
        this.tagQuery = tagQuery;
        this.domainLogger = domainLogger;
    }

    @Override
    public TagResult create(CreateTagCommand command) {
        TagCategoryId categoryId = new TagCategoryId(command.getCategoryId());
        ensureCategoryExists(categoryId);
        ensureNameUnique(null, command.getName(), categoryId);
        Tag tag = new Tag(new TagId(UUID.randomUUID().toString()), command.getName(), categoryId, command.getColor(),
                command.getDescription());
        tag = tagRepository.save(tag);
        domainLogger.operation("创建标签 tagId={} name={} categoryId={}", tag.getId().getValue(), tag.getName(),
                categoryId.getValue());
        return toResult(tag);
    }

    @Override
    public TagResult update(UpdateTagCommand command) {
        TagId tagId = new TagId(command.getId());
        TagCategoryId categoryId = new TagCategoryId(command.getCategoryId());
        ensureCategoryExists(categoryId);
        Tag tag = tagRepository.findById(tagId).orElseThrow(() -> new TagNotFoundException(command.getId()));
        ensureNameUnique(tagId, command.getName(), categoryId);
        tag.setName(command.getName());
        tag.setCategoryId(categoryId);
        tag.setColor(command.getColor());
        tag.setDescription(command.getDescription());
        tag = tagRepository.save(tag);
        domainLogger.operation("更新标签 tagId={} name={} categoryId={}", tag.getId().getValue(), tag.getName(),
                categoryId.getValue());
        return toResult(tag);
    }

    @Override
    public TagResult findById(String id) {
        return toResult(tagQuery.findById(new TagId(id)));
    }

    @Override
    public List<TagResult> findByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return tagQuery.findByIds(ids.stream().map(TagId::new).toList()).stream().map(this::toResult).toList();
    }

    @Override
    public PageResult<TagResult> page(Pageable pageable, String keyword, String categoryId) {
        TagCategoryId tagCategoryId = categoryId == null || categoryId.isBlank() ? null : new TagCategoryId(categoryId);
        PageResult<Tag> tagPage = tagQuery.findPage(pageable.getPage(), pageable.getSize(), keyword, tagCategoryId);
        return new PageResult<>(tagPage.getRecords().stream().map(this::toResult).toList(), tagPage.getTotal(),
                tagPage.getPage(), tagPage.getSize());
    }

    @Override
    public void delete(String id) {
        TagId tagId = new TagId(id);
        tagRepository.deleteById(tagId);
        domainLogger.operation("删除标签 tagId={}", tagId.getValue());
    }

    private void ensureNameUnique(TagId id, String name, TagCategoryId categoryId) {
        if (tagRepository.existsByNameAndCategoryIdAndIdNot(name, categoryId, id)) {
            throw new TagNameDuplicateException(name);
        }
    }

    private void ensureCategoryExists(TagCategoryId categoryId) {
        tagCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new TagCategoryNotFoundException(categoryId.getValue()));
    }

    private TagResult toResult(Tag tag) {
        return new TagResult(tag.getId().getValue(), tag.getName(), tag.getCategoryId().getValue(), tag.getColor(),
                tag.getDescription(), tag.getCreatedBy(), tag.getUpdatedBy(), tag.getCreatedAt(), tag.getUpdatedAt());
    }

}
