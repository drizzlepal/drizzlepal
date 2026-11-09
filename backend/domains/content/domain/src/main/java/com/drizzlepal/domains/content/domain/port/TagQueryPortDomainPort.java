package com.drizzlepal.domains.content.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;

import java.util.List;

import com.drizzlepal.domains.content.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfoDomainValueObj;

/** 标签数据查询端口（由标签领域通过 Dubbo 提供）。 */
public interface TagQueryPortDomainPort extends DomainPort {

    /** 按 ID 集合查找标签信息列表。 */
    List<TagInfoDomainValueObj> findByIds(List<String> tagIds);

    /** 查找标签类别树。 */
    List<TagCategoryNodeDomainValueObj> findTagTree();

}
