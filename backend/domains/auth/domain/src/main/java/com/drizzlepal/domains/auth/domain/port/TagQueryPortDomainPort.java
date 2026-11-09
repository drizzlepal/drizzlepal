package com.drizzlepal.domains.auth.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;
import com.drizzlepal.domains.auth.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.CategoryInfoDomainValueObj;
import java.util.List;

/** 标签数据查询端口（由标签领域通过 Dubbo 提供）。 */
public interface TagQueryPortDomainPort extends DomainPort {

    /** 按 ID 批量查询标签信息。 */
    List<TagInfoDomainValueObj> findByIds(List<String> tagIds);

    /** 查询标签类别树。 */
    List<CategoryInfoDomainValueObj> findCategoryTree();

}
