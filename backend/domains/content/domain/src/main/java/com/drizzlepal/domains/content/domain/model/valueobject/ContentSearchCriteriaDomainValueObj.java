package com.drizzlepal.domains.content.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 内容检索条件。 */
public final class ContentSearchCriteriaDomainValueObj extends AbstractDomainValueObject {

    /**
     * 检索关键词
     */
    private final String keyword;

    /**
     * 归属用户标识
     */
    private final String ownerId;

    /**
     * 内容类型
     */
    private final String type;

    /**
     * 页码
     */
    private final int page;

    /**
     * 每页大小
     */
    private final int size;

    /** 公开域限定：true 时仅检索 PUBLISHED + PUBLIC 文档，忽略 ownerId 过滤（匿名公开检索语义）。 */
    private final boolean publicOnly;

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
    public ContentSearchCriteriaDomainValueObj(String keyword, String ownerId, String type, int page, int size) {
        this(keyword, ownerId, type, page, size, false);
    }

    /**
     * 构造内容检索条件（含公开域限定）。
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
     * @param publicOnly
     *        是否仅检索公开可见文档
     */
    public ContentSearchCriteriaDomainValueObj(String keyword, String ownerId, String type, int page, int size,
            boolean publicOnly) {
        this.keyword = keyword;
        this.ownerId = ownerId;
        this.type = type;
        this.page = page;
        this.size = size;
        this.publicOnly = publicOnly;
    }

    /** 获取检索关键词。 */
    public String getKeyword() {
        return keyword;
    }

    /** 获取归属用户标识。 */
    public String getOwnerId() {
        return ownerId;
    }

    /** 获取内容类型。 */
    public String getType() {
        return type;
    }

    /** 获取页码。 */
    public int getPage() {
        return page;
    }

    /** 获取每页大小。 */
    public int getSize() {
        return size;
    }

    /** 是否仅检索公开可见文档。 */
    public boolean isPublicOnly() {
        return publicOnly;
    }

}
