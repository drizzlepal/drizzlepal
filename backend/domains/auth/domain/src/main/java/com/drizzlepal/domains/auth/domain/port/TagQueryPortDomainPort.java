package com.drizzlepal.domains.auth.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;
import com.drizzlepal.domains.auth.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.CategoryInfoDomainValueObj;
import java.util.List;

/** 标签数据查询端口（由标签领域通过 Dubbo 提供）。 */
public interface TagQueryPortDomainPort extends DomainPort {

    List<TagInfoDomainValueObj> findByIds(List<String> tagIds);

    List<CategoryInfoDomainValueObj> findCategoryTree();

}
