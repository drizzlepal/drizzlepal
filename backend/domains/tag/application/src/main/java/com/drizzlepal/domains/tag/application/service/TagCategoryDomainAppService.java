package com.drizzlepal.domains.tag.application.service;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.tag.domain.exception.InvalidTagCategoryTreeExceptionDomainException;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepositoryDomainRepository;

/** 标签类别领域服务，负责树结构约束。 */
public class TagCategoryDomainAppService implements ApplicationService {

    private final TagCategoryRepositoryDomainRepository tagCategoryRepository;

    /**
     * 构造标签类别领域服务。
     *
     * @param tagCategoryRepository
     *        标签类别仓储
     */
    public TagCategoryDomainAppService(TagCategoryRepositoryDomainRepository tagCategoryRepository) {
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
    public void validateParent(TagCategoryIdDomainValueObj categoryId, TagCategoryIdDomainValueObj parentId) {
        if (parentId == null) {
            return;
        }
        if (parentId.equals(categoryId)) {
            throw new InvalidTagCategoryTreeExceptionDomainException("标签类别不能设置自己为父节点");
        }
        TagCategoryDomainAggregate parent = tagCategoryRepository.findById(parentId)
                .orElseThrow(() -> new InvalidTagCategoryTreeExceptionDomainException("父标签类别不存在"));
        assertNoCycle(categoryId, parent);
    }

    private void assertNoCycle(TagCategoryIdDomainValueObj categoryId, TagCategoryDomainAggregate parent) {
        Set<TagCategoryIdDomainValueObj> visited = new HashSet<>();
        TagCategoryDomainAggregate current = parent;
        while (current != null) {
            if (!visited.add(current.getId())) {
                throw new InvalidTagCategoryTreeExceptionDomainException("标签类别树存在循环引用");
            }
            if (current.getId().equals(categoryId)) {
                throw new InvalidTagCategoryTreeExceptionDomainException("标签类别不能形成循环父子关系");
            }
            Optional<TagCategoryDomainAggregate> next = current.getParentId() == null
                    ? Optional.empty()
                    : tagCategoryRepository.findById(current.getParentId());
            current = next.orElse(null);
        }
    }

}
