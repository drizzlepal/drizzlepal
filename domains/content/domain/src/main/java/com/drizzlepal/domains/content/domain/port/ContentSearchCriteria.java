package com.drizzlepal.domains.content.domain.port;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 内容检索条件。 */
public final class ContentSearchCriteria extends AbstractDomainValueObject {

    private final String keyword;

    private final String ownerId;

    private final String type;

    private final int page;

    private final int size;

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
