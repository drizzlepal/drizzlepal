package com.drizzlepal.domains.content.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.List;
import java.util.Map;

/** 内容检索结果（命中内容 id 列表，顺序即相关性/更新时间序）。 */
public final class ContentSearchOutcomeDomainValueObj extends AbstractDomainValueObject {

    /**
     * 命中的内容标识列表
     */
    private final List<String> contentIds;

    /**
     * 总命中数
     */
    private final long total;

    /**
     * 各内容的高亮片段映射
     */
    private final Map<String, ContentSearchHighlightDomainValueObj> highlights;

    /** 构造内容检索结果（高亮为空）。 */
    public ContentSearchOutcomeDomainValueObj(List<String> contentIds, long total) {
        this(contentIds, total, Map.of());
    }

    /**
     * 构造内容检索结果。
     *
     * @param contentIds
     *        命中的内容标识列表
     * @param total
     *        总命中数
     * @param highlights
     *        各内容的高亮片段映射
     */
    public ContentSearchOutcomeDomainValueObj(List<String> contentIds, long total,
            Map<String, ContentSearchHighlightDomainValueObj> highlights) {
        this.contentIds = contentIds;
        this.total = total;
        this.highlights = highlights;
    }

    /** 获取命中的内容标识列表。 */
    public List<String> getContentIds() {
        return contentIds;
    }

    /** 获取总命中数。 */
    public long getTotal() {
        return total;
    }

    /** 获取各内容的高亮片段映射。 */
    public Map<String, ContentSearchHighlightDomainValueObj> getHighlights() {
        return highlights;
    }

}
