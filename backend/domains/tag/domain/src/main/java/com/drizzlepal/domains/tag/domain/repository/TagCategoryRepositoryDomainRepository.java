package com.drizzlepal.domains.tag.domain.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;

public interface TagCategoryRepositoryDomainRepository extends DomainRepository {

    /** 保存标签类别。 */
    TagCategoryDomainAggregate save(TagCategoryDomainAggregate category);

    /** 按 ID 查找标签类别。 */
    Optional<TagCategoryDomainAggregate> findById(TagCategoryIdDomainValueObj id);

    /** 查找所有标签类别。 */
    List<TagCategoryDomainAggregate> findAll();

    /** 判断名称是否已存在（排除指定 ID）。 */
    boolean existsByNameAndIdNot(String name, TagCategoryIdDomainValueObj id);

    /** 按 ID 删除标签类别。 */
    void deleteById(TagCategoryIdDomainValueObj id);

    /** 分页查找标签类别。 */
    PageResult<TagCategoryDomainAggregate> findPage(int page, int size, String keyword, Boolean selfOnly,
            String operatorId, Set<String> blackCategoryIds, Set<String> whiteCategoryIds);

}
