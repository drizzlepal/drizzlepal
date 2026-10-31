package com.drizzlepal.domains.tag.domain.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;

public interface TagCategoryRepositoryDomainRepository extends DomainRepository {

    TagCategoryDomainAggregate save(TagCategoryDomainAggregate category);

    Optional<TagCategoryDomainAggregate> findById(TagCategoryIdDomainValueObj id);

    List<TagCategoryDomainAggregate> findAll();

    boolean existsByNameAndIdNot(String name, TagCategoryIdDomainValueObj id);

    void deleteById(TagCategoryIdDomainValueObj id);

    PageResult<TagCategoryDomainAggregate> findPage(int page, int size, String keyword, Boolean selfOnly,
            String operatorId, Set<String> blackCategoryIds, Set<String> whiteCategoryIds);

}
