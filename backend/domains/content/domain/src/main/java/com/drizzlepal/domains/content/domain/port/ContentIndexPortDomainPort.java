package com.drizzlepal.domains.content.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentSearchCriteriaDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentSearchOutcomeDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIndexEntryDomainValueObj;

/** 内容全文检索端口（由搜索引擎基础设施提供，故障时应抛出运行时异常以便降级）。 */
public interface ContentIndexPortDomainPort extends DomainPort {

    void index(ContentIndexEntryDomainValueObj entry);

    void delete(String contentId);

    ContentSearchOutcomeDomainValueObj search(ContentSearchCriteriaDomainValueObj criteria);

}
