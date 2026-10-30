package com.drizzlepal.domains.schedule.domain.port;

import java.util.List;

import com.drizzlepal.domains.common.domain.port.DomainPort;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfoDomainValueObj;

/** 标签数据查询端口（由标签领域通过 Dubbo 提供）。 */
public interface TagQueryPortDomainPort extends DomainPort {

    List<TagInfoDomainValueObj> findByIds(List<String> tagIds);

    List<TagCategoryNodeDomainValueObj> findTagTree();

}
