package com.drizzlepal.domains.tag.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;

public interface TagCategoryRepository extends DomainRepository {

    TagCategory save(TagCategory category);

    Optional<TagCategory> findById(TagCategoryId id);

    List<TagCategory> findAll();

    boolean existsByNameAndIdNot(String name, TagCategoryId id);

    void deleteById(TagCategoryId id);

}
