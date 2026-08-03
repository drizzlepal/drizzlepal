package com.drizzlepal.domains.tag.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;

public interface TagCategoryRepository {

    TagCategory save(TagCategory category);

    Optional<TagCategory> findById(TagCategoryId id);

    List<TagCategory> findAll();

    void deleteById(TagCategoryId id);

}
