package com.drizzlepal.domains.schedule.domain.port;

import java.util.List;

import com.drizzlepal.domains.common.domain.port.DomainPort;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagCategoryNode;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfo;

/** 标签数据查询端口（由标签领域通过 Dubbo 提供）。 */
public interface TagQueryPort extends DomainPort {

    List<TagInfo> findByIds(List<String> tagIds);

    List<TagCategoryNode> findTagTree();

}
