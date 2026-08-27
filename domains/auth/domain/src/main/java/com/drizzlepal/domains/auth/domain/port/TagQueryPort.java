package com.drizzlepal.domains.auth.domain.port;

import java.util.List;

/** 标签数据查询端口（由标签领域通过 Dubbo 提供）。 */
public interface TagQueryPort {

    List<TagInfo> findByIds(List<String> tagIds);

    List<CategoryInfo> findCategoryTree();

}
