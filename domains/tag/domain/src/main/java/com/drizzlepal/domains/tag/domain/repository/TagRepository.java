package com.drizzlepal.domains.tag.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;

public interface TagRepository {

    Tag save(Tag tag);

    Optional<Tag> findById(TagId id);

    List<Tag> findAll();

    List<Tag> findByCategoryId(TagCategoryId categoryId);

    void deleteById(TagId id);

}
