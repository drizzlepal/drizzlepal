package com.drizzlepal.domains.content.domain.port;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 内容检索条件。 */
public final class ContentSearchCriteria extends AbstractDomainValueObject {

    private final String keyword;

    private final String ownerId;

    private final String type;

    private final int page;

    private final int size;

    /**
     * 构造内容检索条件。
     *
     * @param keyword
     *        检索关键词
     * @param ownerId
     *        归属用户标识
     * @param type
     *        内容类型
     * @param page
     *        页码
     * @param size
     *        每页大小
     */
    public ContentSearchCriteria(String keyword, String ownerId, String type, int page, int size) {
        this.keyword = keyword;
        this.ownerId = ownerId;
        this.type = type;
        this.page = page;
        this.size = size;
    }

    public String getKeyword() {
        return keyword;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getType() {
        return type;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

}
