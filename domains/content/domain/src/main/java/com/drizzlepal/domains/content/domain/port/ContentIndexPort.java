package com.drizzlepal.domains.content.domain.port;

/** 内容全文检索端口（由搜索引擎基础设施提供，故障时应抛出运行时异常以便降级）。 */
public interface ContentIndexPort {

    void index(ContentIndexEntry entry);

    void delete(String contentId);

    ContentSearchOutcome search(ContentSearchCriteria criteria);

}
