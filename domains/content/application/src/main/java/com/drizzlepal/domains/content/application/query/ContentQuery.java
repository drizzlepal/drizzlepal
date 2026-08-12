package com.drizzlepal.domains.content.application.query;

import java.util.List;

import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.content.domain.model.aggregate.Content;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentId;

public interface ContentQuery {

    Content findById(ContentId id);

    List<Content> findByIds(List<ContentId> ids);

    PageResult<Content> findPage(int page, int size, String keyword, String type, List<String> tagIds, String ownerId);

}
