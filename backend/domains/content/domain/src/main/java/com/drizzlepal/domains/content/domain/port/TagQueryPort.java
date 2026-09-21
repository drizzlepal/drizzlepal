package com.drizzlepal.domains.content.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;

import java.util.List;

import com.drizzlepal.domains.content.domain.model.valueobject.TagCategoryNode;
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfo;

/** 标签数据查询端口（由标签领域通过 Dubbo 提供）。 */
public interface TagQueryPort extends DomainPort {

    List<TagInfo> findByIds(List<String> tagIds);

    List<TagCategoryNode> findTagTree();

}
