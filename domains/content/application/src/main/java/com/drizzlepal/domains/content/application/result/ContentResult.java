package com.drizzlepal.domains.content.application.result;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.content.domain.model.valueobject.TagInfo;
import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

/** 内容结果（含已装配的标签与附件信息）。 */
public class ContentResult extends AbstractApplicationResult {

    private final String id;
    private final String ownerId;
    private final String type;
    private final String title;
    private final String summary;
    private final String bodyFormat;
    private final String body;
    private final String status;
    private final String visibility;
    private final String coverObjectKey;
    private final List<TagInfo> tags;
    private final List<AttachmentResult> attachments;
    private final ContentHighlightResult highlight;
    private final String createdBy;
    private final String updatedBy;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    /**
     * 构造内容结果。
     *
     * @param id
     *        内容ID
     * @param ownerId
     *        拥有者ID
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
     *        内容状态
     * @param visibility
     *        可见性
     * @param coverObjectKey
     *        封面对象键
     * @param tags
     *        标签列表
     * @param attachments
     *        附件列表
     * @param highlight
     *        检索高亮结果
     * @param createdBy
     *        创建人
     * @param updatedBy
     *        更新人
     * @param createdAt
     *        创建时间
     * @param updatedAt
     *        更新时间
     */
    public ContentResult(String id, String ownerId, String type, String title, String summary, String bodyFormat,
            String body, String status, String visibility, String coverObjectKey, List<TagInfo> tags,
            List<AttachmentResult> attachments, ContentHighlightResult highlight, String createdBy, String updatedBy,
            LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.ownerId = ownerId;
        this.type = type;
        this.title = title;
        this.summary = summary;
        this.bodyFormat = bodyFormat;
        this.body = body;
        this.status = status;
        this.visibility = visibility;
        this.coverObjectKey = coverObjectKey;
        this.tags = tags;
        this.attachments = attachments;
        this.highlight = highlight;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() {
        return id;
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

    public String getBodyFormat() {
        return bodyFormat;
    }

    public String getBody() {
        return body;
    }

    public String getStatus() {
        return status;
    }

    public String getVisibility() {
        return visibility;
    }

    public String getCoverObjectKey() {
        return coverObjectKey;
    }

    public List<TagInfo> getTags() {
        return tags;
    }

    public List<AttachmentResult> getAttachments() {
        return attachments;
    }

    public ContentHighlightResult getHighlight() {
        return highlight;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

}
