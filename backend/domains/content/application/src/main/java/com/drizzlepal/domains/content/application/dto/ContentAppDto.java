package com.drizzlepal.domains.content.application.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.content.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 内容结果（含已装配的标签与附件信息）。 */
public class ContentAppDto implements ApplicationDto {

    /** 内容ID。 */
    private final String id;
    /** 拥有者ID。 */
    private final String ownerId;
    /** 内容类型。 */
    private final String type;
    /** 标题。 */
    private final String title;
    /** 摘要。 */
    private final String summary;
    /** 正文格式。 */
    private final String bodyFormat;
    /** 正文。 */
    private final String body;
    /** 内容状态。 */
    private final String status;
    /** 可见性。 */
    private final String visibility;
    /** 封面对象键。 */
    private final String coverObjectKey;
    /** 阅读热度（GET /api/contents/{id} 命中时自增）。 */
    private final Integer heatScore;
    /** 标签列表。 */
    private final List<TagInfoDomainValueObj> tags;
    /** 附件列表。 */
    private final List<AttachmentAppDto> attachments;
    /** 检索高亮结果。 */
    private final ContentHighlightAppDto highlight;
    /** 创建人。 */
    private final String createdBy;
    /** 更新人。 */
    private final String updatedBy;
    /** 创建时间。 */
    private final LocalDateTime createdAt;
    /** 更新时间。 */
    private final LocalDateTime updatedAt;
    /** 作者展示名（可为 null）。 */
    private final String authorName;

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
     * @param heatScore
     *        阅读热度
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
     * @param authorName
     *        作者展示名（可为 null）
     */
    public ContentAppDto(String id, String ownerId, String type, String title, String summary, String bodyFormat,
            String body, String status, String visibility, String coverObjectKey, Integer heatScore,
            List<TagInfoDomainValueObj> tags, List<AttachmentAppDto> attachments, ContentHighlightAppDto highlight,
            String createdBy, String updatedBy, LocalDateTime createdAt, LocalDateTime updatedAt, String authorName) {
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
        this.heatScore = heatScore;
        this.tags = tags;
        this.attachments = attachments;
        this.highlight = highlight;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.authorName = authorName;
    }

    /**
     * 构造内容结果（作者展示名缺省为 null）。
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
     * @param heatScore
     *        阅读热度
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
     * @deprecated 保留旧构造签名（作者展示名缺省），新代码请使用 19 参构造。
     */
    @Deprecated
    public ContentAppDto(String id, String ownerId, String type, String title, String summary, String bodyFormat,
            String body, String status, String visibility, String coverObjectKey, Integer heatScore,
            List<TagInfoDomainValueObj> tags, List<AttachmentAppDto> attachments, ContentHighlightAppDto highlight,
            String createdBy, String updatedBy, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this(id, ownerId, type, title, summary, bodyFormat, body, status, visibility, coverObjectKey, heatScore, tags,
                attachments, highlight, createdBy, updatedBy, createdAt, updatedAt, null);
    }

    /**
     * 复制内容结果并覆盖作者展示名。
     *
     * @param authorName
     *        作者展示名
     * @return 携带作者展示名的新结果
     */
    public ContentAppDto withAuthor(String authorName) {
        return new ContentAppDto(id, ownerId, type, title, summary, bodyFormat, body, status, visibility,
                coverObjectKey, heatScore, tags, attachments, highlight, createdBy, updatedBy, createdAt, updatedAt,
                authorName);
    }

    /** 获取内容ID。 */
    public String getId() {
        return id;
    }

    /** 获取拥有者ID。 */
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

    /** 获取正文格式。 */
    public String getBodyFormat() {
        return bodyFormat;
    }

    /** 获取正文。 */
    public String getBody() {
        return body;
    }

    /** 获取内容状态。 */
    public String getStatus() {
        return status;
    }

    /** 获取可见性。 */
    public String getVisibility() {
        return visibility;
    }

    /** 获取封面对象键。 */
    public String getCoverObjectKey() {
        return coverObjectKey;
    }

    /** 获取阅读热度（GET /api/contents/{id} 命中时自增）。 */
    public Integer getHeatScore() {
        return heatScore;
    }

    /** 获取标签列表。 */
    public List<TagInfoDomainValueObj> getTags() {
        return tags;
    }

    /** 获取附件列表。 */
    public List<AttachmentAppDto> getAttachments() {
        return attachments;
    }

    /** 获取检索高亮结果。 */
    public ContentHighlightAppDto getHighlight() {
        return highlight;
    }

    /** 获取创建人。 */
    public String getCreatedBy() {
        return createdBy;
    }

    /** 获取更新人。 */
    public String getUpdatedBy() {
        return updatedBy;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 获取更新时间。 */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /**
     * 获取作者展示名。
     *
     * @return 作者展示名（可能为 null）
     */
    public String getAuthorName() {
        return authorName;
    }

}
