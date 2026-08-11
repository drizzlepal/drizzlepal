package com.drizzlepal.domains.content.domain.port;

import java.util.List;

/** 内容检索结果（命中内容 id 列表，顺序即相关性/更新时间序）。 */
public final class ContentSearchOutcome {

    private final List<String> contentIds;

    private final long total;

    public ContentSearchOutcome(List<String> contentIds, long total) {
        this.contentIds = contentIds;
        this.total = total;
    }

    public List<String> getContentIds() {
        return contentIds;
    }

    public long getTotal() {
        return total;
    }

}
