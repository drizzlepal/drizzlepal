package com.drizzlepal.domains.tag.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;

public interface TagRepository extends DomainRepository {

    Tag save(Tag tag);

    Optional<Tag> findById(TagId id);

    List<Tag> findAll();

    List<Tag> findByCategoryId(TagCategoryId categoryId);

    boolean existsByNameAndCategoryIdAndIdNot(String name, TagCategoryId categoryId, TagId id);

    void deleteById(TagId id);

}
