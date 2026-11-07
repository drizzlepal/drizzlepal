package com.drizzlepal.domains.content.application.dto;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 内容修订版本结果。 */
public class RevisionAppDto implements ApplicationDto {

    /** 版本号。 */
    private final int revNo;
    /** 标题。 */
    private final String title;
    /** 摘要。 */
    private final String summary;
    /** 正文。 */
    private final String body;
    /** 变更说明。 */
    private final String changeNote;
    /** 更新人。 */
    private final String updatedBy;
    /** 创建时间。 */
    private final LocalDateTime createdAt;

    /**
     * 构造内容修订版本结果。
     *
     * @param revNo
     *        版本号
     * @param title
     *        标题
     * @param summary
     *        摘要
     * @param body
     *        正文
     * @param changeNote
     *        变更说明
     * @param updatedBy
     *        更新人
     * @param createdAt
     *        创建时间
     */
    public RevisionAppDto(int revNo, String title, String summary, String body, String changeNote, String updatedBy,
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
