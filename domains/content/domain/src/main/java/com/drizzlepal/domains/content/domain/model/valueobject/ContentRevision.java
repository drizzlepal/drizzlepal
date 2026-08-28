package com.drizzlepal.domains.content.domain.model.valueobject;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 内容修订版本快照。 */
public final class ContentRevision extends AbstractDomainValueObject {

    private final String id;

    private final String contentId;

    private final int revNo;

    private final String title;

    private final String summary;

    private final String body;

    private final String changeNote;

    private final String updatedBy;

    private final LocalDateTime createdAt;

    public ContentRevision(String id, String contentId, int revNo, String title, String summary, String body,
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
