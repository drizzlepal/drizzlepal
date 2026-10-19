package com.drizzlepal.domains.tag.domain.service;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.tag.domain.exception.InvalidTagCategoryTreeException;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.common.domain.service.AbstractDomainService;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;

/** 标签类别领域服务，负责树结构约束。 */
public class TagCategoryDomainService extends AbstractDomainService {

    private final TagCategoryRepository tagCategoryRepository;

    /**
     * 构造标签类别领域服务。
     *
     * @param tagCategoryRepository
     *        标签类别仓储
     */
    public TagCategoryDomainService(TagCategoryRepository tagCategoryRepository) {
        this.tagCategoryRepository = tagCategoryRepository;
    }

    /**
     * 校验父类别合法性（非自身引用、非循环引用）。
     *
     * @param categoryId
     *        当前类别标识
     * @param parentId
     *        候选父类别标识
     */
    public void validateParent(TagCategoryId categoryId, TagCategoryId parentId) {
        if (parentId == null) {
            return;
        }
        if (parentId.equals(categoryId)) {
            throw new InvalidTagCategoryTreeException("标签类别不能设置自己为父节点");
        }
        TagCategory parent = tagCategoryRepository.findById(parentId)
                .orElseThrow(() -> new InvalidTagCategoryTreeException("父标签类别不存在"));
        assertNoCycle(categoryId, parent);
    }

    private void assertNoCycle(TagCategoryId categoryId, TagCategory parent) {
        Set<TagCategoryId> visited = new HashSet<>();
        TagCategory current = parent;
        while (current != null) {
            if (!visited.add(current.getId())) {
                throw new InvalidTagCategoryTreeException("标签类别树存在循环引用");
            }
            if (current.getId().equals(categoryId)) {
                throw new InvalidTagCategoryTreeException("标签类别不能形成循环父子关系");
            }
            Optional<TagCategory> next = current.getParentId() == null
                    ? Optional.empty()
                    : tagCategoryRepository.findById(current.getParentId());
            current = next.orElse(null);
        }
    }

}
