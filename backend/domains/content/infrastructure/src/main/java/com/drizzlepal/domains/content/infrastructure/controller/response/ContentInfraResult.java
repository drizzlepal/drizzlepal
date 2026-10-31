package com.drizzlepal.domains.content.infrastructure.controller.response;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 内容详情响应。 */
public class ContentInfraResult implements InfrastructureResponse {

    private final String id;
    private final String ownerId;
    private final String authorName;
    private final String type;
    private final String title;
    private final String summary;
    private final String bodyFormat;
    private final String body;
    private final String status;
    private final String visibility;
    private final String coverObjectKey;
    /** 阅读热度。 */
    private final Integer heatScore;
    private final List<ContentTagInfraResult> tags;
    private final List<AttachmentInfraResult> attachments;
    private final ContentHighlightInfraResult highlight;
    private final String createdBy;
    private final String updatedBy;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    /**
     * 构造 ContentInfraResult。
     *
     * @param id
     *        内容 ID
     * @param ownerId
     *        属主 ID
     * @param authorName
     *        作者展示名（可为 null）
     * @param type
     *        内容类型
     * @param title
     *        标题
     * @param summary
     *        摘要
     * @param bodyFormat
     *        正文格式
     * @param body
     *        正文
     * @param status
     *        状态
     * @param visibility
     *        可见性
     * @param coverObjectKey
     *        封面对象键
     * @param heatScore
     *        阅读热度
     * @param tags
     *        标签列表
     * @param attachments
     *        附件列表
     * @param highlight
     *        搜索高亮
     * @param createdBy
     *        创建人
     * @param updatedBy
     *        更新人
     * @param createdAt
     *        创建时间
     * @param updatedAt
     *        更新时间
     */
    public ContentInfraResult(String id, String ownerId, String authorName, String type, String title, String summary,
            String bodyFormat, String body, String status, String visibility, String coverObjectKey, Integer heatScore,
            List<ContentTagInfraResult> tags, List<AttachmentInfraResult> attachments,
            ContentHighlightInfraResult highlight, String createdBy, String updatedBy, LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        this.id = id;
        this.ownerId = ownerId;
        this.authorName = authorName;
        this.type = type;
        this.title = title;
        this.summary = summary;
        this.bodyFormat = bodyFormat;
        this.body = body;
        this.status = status;
        this.visibility = visibility;
        this.coverObjectKey = coverObjectKey;
        this.heatScore = heatScore;
        this.tags = tags;
        this.attachments = attachments;
        this.highlight = highlight;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /**
     * 获取内容 ID。
     *
     * @return 内容 ID
     */
    public String getId() {
        return id;
    }

    /**
     * 获取属主 ID。
     *
     * @return 属主 ID
     */
    public String getOwnerId() {
        return ownerId;
    }

    /**
     * 获取作者展示名。
     *
     * @return 作者展示名（可能为 null）
     */
    public String getAuthorName() {
        return authorName;
    }

    /**
     * 获取内容类型。
     *
     * @return 内容类型
     */
    public String getType() {
        return type;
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
     * 获取正文格式。
     *
     * @return 正文格式
     */
    public String getBodyFormat() {
        return bodyFormat;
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
     * 获取状态。
     *
     * @return 状态
     */
    public String getStatus() {
        return status;
    }

    /**
     * 获取可见性。
     *
     * @return 可见性
     */
    public String getVisibility() {
        return visibility;
    }

    /**
     * 获取封面对象键。
     *
     * @return 封面对象键
     */
    public String getCoverObjectKey() {
        return coverObjectKey;
    }

    public Integer getHeatScore() {
        return heatScore;
    }

    /**
     * 获取标签列表。
     *
     * @return 标签列表
     */
    public List<ContentTagInfraResult> getTags() {
        return tags;
    }

    /**
     * 获取附件列表。
     *
     * @return 附件列表
     */
    public List<AttachmentInfraResult> getAttachments() {
        return attachments;
    }

    /**
     * 获取搜索高亮。
     *
     * @return 搜索高亮
     */
    public ContentHighlightInfraResult getHighlight() {
        return highlight;
    }

    /**
     * 获取创建人。
     *
     * @return 创建人
     */
    public String getCreatedBy() {
        return createdBy;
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

    /**
     * 获取更新时间。
     *
     * @return 更新时间
     */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

}
