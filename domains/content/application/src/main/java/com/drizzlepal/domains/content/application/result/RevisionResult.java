package com.drizzlepal.domains.content.application.result;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

/** 内容修订版本结果。 */
public class RevisionResult extends AbstractApplicationResult {

    private final int revNo;
    private final String title;
    private final String summary;
    private final String body;
    private final String changeNote;
    private final String updatedBy;
    private final LocalDateTime createdAt;

    public RevisionResult(int revNo, String title, String summary, String body, String changeNote, String updatedBy,
            LocalDateTime createdAt) {
        this.revNo = revNo;
        this.title = title;
        this.summary = summary;
        this.body = body;
        this.changeNote = changeNote;
        this.updatedBy = updatedBy;
        this.createdAt = createdAt;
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
