package com.drizzlepal.domains.content.domain.model.valueobject;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 内容修订版本快照。 */
public final class ContentRevisionDomainValueObj extends AbstractDomainValueObject {

    private final String id;

    private final String contentId;

    private final int revNo;

    private final String title;

    private final String summary;

    private final String body;

    private final String changeNote;

    private final String updatedBy;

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
    public ContentRevisionDomainValueObj(String id, String contentId, int revNo, String title, String summary, String body,
            String changeNote, String updatedBy, LocalDateTime createdAt) {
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
