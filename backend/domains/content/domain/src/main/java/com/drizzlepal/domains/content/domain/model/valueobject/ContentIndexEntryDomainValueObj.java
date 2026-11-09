package com.drizzlepal.domains.content.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 内容全文索引条目（供搜索引擎索引）。 */
public final class ContentIndexEntryDomainValueObj extends AbstractDomainValueObject {

    /**
     * 内容标识
     */
    private final String contentId;

    /**
     * 归属用户标识
     */
    private final String ownerId;

    /**
     * 内容类型
     */
    private final String type;

    /**
     * 标题
     */
    private final String title;

    /**
     * 摘要
     */
    private final String summary;

    /**
     * 正文
     */
    private final String body;

    /**
     * 附件提取文本
     */
    private final String attachmentText;

    /**
     * 内容状态
     */
    private final String status;

    /**
     * 可见性
     */
    private final String visibility;

    /**
     * 最后更新时间戳
     */
    private final long updatedAt;

    /**
     * 构造内容全文索引条目。
     *
     * @param contentId
     *        内容标识
     * @param ownerId
     *        归属用户标识
     * @param type
     *        内容类型
     * @param title
     *        标题
     * @param summary
     *        摘要
     * @param body
     *        正文
     * @param attachmentText
     *        附件提取文本
     * @param status
     *        内容状态
     * @param visibility
     *        可见性
     * @param updatedAt
     *        最后更新时间戳
     */
    public ContentIndexEntryDomainValueObj(String contentId, String ownerId, String type, String title, String summary,
            String body, String attachmentText, String status, String visibility, long updatedAt) {
        this.contentId = contentId;
        this.ownerId = ownerId;
        this.type = type;
        this.title = title;
        this.summary = summary;
        this.body = body;
        this.attachmentText = attachmentText;
        this.status = status;
        this.visibility = visibility;
        this.updatedAt = updatedAt;
    }

    /** 获取内容标识。 */
    public String getContentId() {
        return contentId;
    }

    /** 获取归属用户标识。 */
    public String getOwnerId() {
        return ownerId;
    }

    /** 获取内容类型。 */
    public String getType() {
        return type;
    }

    /** 获取标题。 */
    public String getTitle() {
        return title;
    }

    /** 获取摘要。 */
    public String getSummary() {
        return summary;
    }

    /** 获取正文。 */
    public String getBody() {
        return body;
    }

    /** 获取附件提取文本。 */
    public String getAttachmentText() {
        return attachmentText;
    }

    /** 获取内容状态。 */
    public String getStatus() {
        return status;
    }

    /** 获取可见性。 */
    public String getVisibility() {
        return visibility;
    }

    /** 获取最后更新时间戳。 */
    public long getUpdatedAt() {
        return updatedAt;
    }

}
