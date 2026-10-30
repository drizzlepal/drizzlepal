package com.drizzlepal.domains.content.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 内容全文索引条目（供搜索引擎索引）。 */
public final class ContentIndexEntryDomainValueObj extends AbstractDomainValueObject {

    private final String contentId;

    private final String ownerId;

    private final String type;

    private final String title;

    private final String summary;

    private final String body;

    private final String attachmentText;

    private final String status;

    private final String visibility;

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
    public ContentIndexEntryDomainValueObj(String contentId, String ownerId, String type, String title, String summary, String body,
            String attachmentText, String status, String visibility, long updatedAt) {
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

    public String getContentId() {
        return contentId;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getSummary() {
        return summary;
    }

    public String getBody() {
        return body;
    }

    public String getAttachmentText() {
        return attachmentText;
    }

    public String getStatus() {
        return status;
    }

    public String getVisibility() {
        return visibility;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

}
