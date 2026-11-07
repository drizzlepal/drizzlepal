package com.drizzlepal.domains.content.infrastructure.controller.response;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 内容修订版本响应。 */
public class RevisionInfraResult implements InfrastructureResponse {

    /** 修订版本号。 */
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
     * 构造 RevisionInfraResult。
     *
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
     *        更新人
     * @param createdAt
     *        创建时间
     */
    public RevisionInfraResult(int revNo, String title, String summary, String body, String changeNote,
            String updatedBy, LocalDateTime createdAt) {
        this.revNo = revNo;
        this.title = title;
        this.summary = summary;
        this.body = body;
        this.changeNote = changeNote;
        this.updatedBy = updatedBy;
        this.createdAt = createdAt;
    }

    /**
     * 获取修订版本号。
     *
     * @return 修订版本号
     */
    public int getRevNo() {
        return revNo;
    }

    /**
     * 获取标题。
     *
     * @return 标题
     */
    public String getTitle() {
        return title;
    }

    /**
     * 获取摘要。
     *
     * @return 摘要
     */
    public String getSummary() {
        return summary;
    }

    /**
     * 获取正文。
     *
     * @return 正文
     */
    public String getBody() {
        return body;
    }

    /**
     * 获取变更说明。
     *
     * @return 变更说明
     */
    public String getChangeNote() {
        return changeNote;
    }

    /**
     * 获取更新人。
     *
     * @return 更新人
     */
    public String getUpdatedBy() {
        return updatedBy;
    }

    /**
     * 获取创建时间。
     *
     * @return 创建时间
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

}
