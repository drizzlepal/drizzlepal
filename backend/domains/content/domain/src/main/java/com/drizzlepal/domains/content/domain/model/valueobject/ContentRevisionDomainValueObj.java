package com.drizzlepal.domains.content.domain.model.valueobject;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 内容修订版本快照。 */
public final class ContentRevisionDomainValueObj extends AbstractDomainValueObject {

    /**
     * 修订标识
     */
    private final String id;

    /**
     * 所属内容标识
     */
    private final String contentId;

    /**
     * 修订版本号
     */
    private final int revNo;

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
     * 变更说明
     */
    private final String changeNote;

    /**
     * 更新人标识
     */
    private final String updatedBy;

    /**
     * 创建时间
     */
    private final LocalDateTime createdAt;

    /**
     * 构造内容修订版本快照。
     *
     * @param id
     *        修订标识
     * @param contentId
     *        所属内容标识
     * @param revNo
     *        修订版本号
     * @param title
     *        标题
     * @param summary
     *        摘要
     * @param body
     *        正文
     * @param changeNote
     *        变更说明
     * @param updatedBy
     *        更新人标识
     * @param createdAt
     *        创建时间
     */
    public ContentRevisionDomainValueObj(String id, String contentId, int revNo, String title, String summary,
            String body, String changeNote, String updatedBy, LocalDateTime createdAt) {
        this.id = id;
        this.contentId = contentId;
        this.revNo = revNo;
        this.title = title;
        this.summary = summary;
        this.body = body;
        this.changeNote = changeNote;
        this.updatedBy = updatedBy;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getContentId() {
        return contentId;
    }

    public int getRevNo() {
        return revNo;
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

    public String getChangeNote() {
        return changeNote;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

}
