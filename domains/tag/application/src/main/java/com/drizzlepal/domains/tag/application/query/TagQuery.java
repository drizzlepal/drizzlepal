package com.drizzlepal.domains.tag.application.query;

import com.drizzlepal.domains.tag.application.model.DomainApplicationPage;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;

public interface TagQuery {

    DomainApplicationPage<Tag> findPage(int page, int size, String keyword, TagCategoryId categoryId);

    Tag findById(TagId id);

}
