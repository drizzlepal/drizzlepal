package com.drizzlepal.domains.auth.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;
import java.util.List;

/** 标签数据查询端口（由标签领域通过 Dubbo 提供）。 */
public interface TagQueryPort extends DomainPort {

    List<TagInfo> findByIds(List<String> tagIds);

    List<CategoryInfo> findCategoryTree();

}
