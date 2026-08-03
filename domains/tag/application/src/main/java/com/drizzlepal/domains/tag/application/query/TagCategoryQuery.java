package com.drizzlepal.domains.tag.application.query;

import com.drizzlepal.domains.tag.application.model.DomainApplicationPage;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;

public interface TagCategoryQuery {

    DomainApplicationPage<TagCategory> findPage(int page, int size, String keyword);

    TagCategory findById(TagCategoryId id);

}
