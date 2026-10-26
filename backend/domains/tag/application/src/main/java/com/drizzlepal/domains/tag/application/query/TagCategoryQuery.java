package com.drizzlepal.domains.tag.application.query;

import com.drizzlepal.domains.common.application.query.ApplicationQuery;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.tag.application.authorization.TagDataScopeResult;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;

public interface TagCategoryQuery extends ApplicationQuery {

    PageResult<TagCategory> findPage(int page, int size, String keyword, TagDataScopeResult scope);

    TagCategory findById(TagCategoryId id);

}
