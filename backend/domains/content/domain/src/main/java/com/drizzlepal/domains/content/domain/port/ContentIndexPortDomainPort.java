package com.drizzlepal.domains.content.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentSearchCriteriaDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentSearchOutcomeDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIndexEntryDomainValueObj;

/** 内容全文检索端口（由搜索引擎基础设施提供，故障时应抛出运行时异常以便降级）。 */
public interface ContentIndexPortDomainPort extends DomainPort {

    /** 索引内容。 */
    void index(ContentIndexEntryDomainValueObj entry);

    /** 按内容 ID 删除索引。 */
    void delete(String contentId);

    /** 全文检索内容。 */
    ContentSearchOutcomeDomainValueObj search(ContentSearchCriteriaDomainValueObj criteria);

}
