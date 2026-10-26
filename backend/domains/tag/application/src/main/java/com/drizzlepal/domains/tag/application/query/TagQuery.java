package com.drizzlepal.domains.tag.application.query;

import java.util.List;

import com.drizzlepal.domains.common.application.query.ApplicationQuery;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.tag.application.authorization.TagDataScopeResult;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;

public interface TagQuery extends ApplicationQuery {

    PageResult<Tag> findPage(int page, int size, String keyword, TagCategoryId categoryId, TagDataScopeResult scope);

    Tag findById(TagId id);

    List<Tag> findByIds(List<TagId> ids);

}
