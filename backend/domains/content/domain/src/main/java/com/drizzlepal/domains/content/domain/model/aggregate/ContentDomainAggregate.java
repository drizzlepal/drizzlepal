package com.drizzlepal.domains.content.domain.model.aggregate;

import java.util.List;
import java.util.Objects;

import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.content.domain.model.enums.ContentStatusDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.ContentTypeDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.VisibilityDomainEnum;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIdDomainValueObj;

/** 内容聚合：笔记/文章/文档/多媒体等统一抽象，正文存原文（markdown），不做渲染。 */
public class ContentDomainAggregate extends AbstractAuditableAggregate {

    /**
     * 内容标识
     */
    private final ContentIdDomainValueObj id;

    /**
     * 归属用户标识
     */
    private final String ownerId;

    /**
     * 内容类型
     */
    private ContentTypeDomainEnum type;

    /**
     * 标题
     */
    private String title;

    /**
     * 摘要
     */
    private String summary;

    /**
     * 正文格式；不支持正文的类型恒为 null，支持正文的类型缺省取类型默认格式（MARKDOWN）
     */
    private String bodyFormat;

    /**
     * 正文内容
     */
    private String body;

    /**
     * 内容状态，默认 DRAFT
     */
    private ContentStatusDomainEnum status;

    /**
     * 可见性，默认 PRIVATE
     */
    private VisibilityDomainEnum visibility;

    /**
     * 封面对象存储键
     */
    private String coverObjectKey;

    /** 阅读热度（GET /api/contents/{id} 命中时自增，供公开列表按热度排序）。 */
    private Integer heatScore;

    /** 创建幂等键：同一属主下相同键重复提交时复用已创建内容。 */
    private String idempotencyKey;

    /** 内容指纹：短时间窗口内相同属主、相同指纹的重复提交复用已创建内容。 */
    private String contentHash;

    /**
     * 标签标识列表
     */
    private List<String> tagIds;

    /** 构造内容聚合：笔记/文章/文档/多媒体等统一抽象，正文存原文（markdown），不做渲染。 */
    public ContentDomainAggregate(ContentIdDomainValueObj id, String ownerId, ContentTypeDomainEnum type, String title,
            String summary, String bodyFormat, String body, ContentStatusDomainEnum status,
            VisibilityDomainEnum visibility, String coverObjectKey) {
        this(id, ownerId, type, title, summary, bodyFormat, body, status, visibility, coverObjectKey, List.of());
    }

    /**
     * 构造内容聚合。
     *
     * @param id
     *        内容标识
     * @param ownerId
     *        归属用户标识
     * @param type
     *        内容类型
     * @param title
     *        标题
     * @param summary
     *        摘要
     * @param bodyFormat
     *        正文格式；不支持正文的类型恒为 null，支持正文的类型缺省取类型默认格式（MARKDOWN）
     * @param body
     *        正文内容
     * @param status
     *        内容状态，默认 DRAFT
     * @param visibility
     *        可见性，默认 PRIVATE
     * @param coverObjectKey
     *        封面对象存储键
     * @param tagIds
     *        标签标识列表
     */
    public ContentDomainAggregate(ContentIdDomainValueObj id, String ownerId, ContentTypeDomainEnum type, String title,
            String summary, String bodyFormat, String body, ContentStatusDomainEnum status,
            VisibilityDomainEnum visibility, String coverObjectKey, List<String> tagIds) {
        this.id = id;
        this.ownerId = requireText(ownerId, "内容归属用户不能为空");
        this.type = requireNotNull(type, "内容类型不能为空");
        this.title = requireText(title, "内容标题不能为空");
        this.summary = summary;
        this.bodyFormat = normalizeBodyFormat(type, bodyFormat);
        this.body = type.allowsBody() ? body : null;
        this.status = status == null ? ContentStatusDomainEnum.DRAFT : status;
        this.visibility = visibility == null ? VisibilityDomainEnum.PRIVATE : visibility;
        this.coverObjectKey = coverObjectKey;
        this.heatScore = 0;
        this.tagIds = normalizeTagIds(tagIds);
    }

    /**
     * 按类型能力归一化正文格式：不支持正文的类型恒为 null；支持正文的类型缺省取类型默认格式。
     *
     * @param type
     *        内容类型
     * @param bodyFormat
     *        请求的正文格式
     * @return 归一化后的正文格式
     */
    private static String normalizeBodyFormat(ContentTypeDomainEnum type, String bodyFormat) {
        if (!type.allowsBody()) {
            return null;
        }
        return bodyFormat == null || bodyFormat.isBlank() ? type.getDefaultBodyFormat() : bodyFormat;
    }

    /** 获取内容标识。 */
    public ContentIdDomainValueObj getId() {
        return id;
    }

    /** 获取归属用户标识。 */
    public String getOwnerId() {
        return ownerId;
    }

    /** 获取内容类型。 */
    public ContentTypeDomainEnum getType() {
        return type;
    }

    /** 设置内容类型。 */
    public void setType(ContentTypeDomainEnum type) {
        this.type = requireNotNull(type, "内容类型不能为空");
    }

    /** 获取标题。 */
    public String getTitle() {
        return title;
    }

    /** 设置标题。 */
    public void setTitle(String title) {
        this.title = requireText(title, "内容标题不能为空");
    }

    /** 获取摘要。 */
    public String getSummary() {
        return summary;
    }

    /** 设置摘要。 */
    public void setSummary(String summary) {
        this.summary = summary;
    }

    /** 获取正文格式。 */
    public String getBodyFormat() {
        return bodyFormat;
    }

    /** 设置正文格式。 */
    public void setBodyFormat(String bodyFormat) {
        this.bodyFormat = normalizeBodyFormat(this.type, bodyFormat);
    }

    /** 获取正文内容。 */
    public String getBody() {
        return body;
    }

    /** 设置正文内容。 */
    public void setBody(String body) {
        this.body = body;
    }

    /** 获取内容状态。 */
    public ContentStatusDomainEnum getStatus() {
        return status;
    }

    /**
     * 发布内容：草稿 → 已发布；非草稿状态抛出 {@link IllegalStateTransitionException}。
     */
    public void publish() {
        requireStatusIn(ContentStatusDomainEnum.DRAFT, "发布");
        this.status = ContentStatusDomainEnum.PUBLISHED;
    }

    /**
     * 取消发布：已发布 → 草稿；非已发布状态抛出 {@link IllegalStateTransitionException}。
     */
    public void unpublish() {
        requireStatusIn(ContentStatusDomainEnum.PUBLISHED, "取消发布");
        this.status = ContentStatusDomainEnum.DRAFT;
    }

    /**
     * 归档内容：草稿或已发布 → 已归档；其余状态抛出 {@link IllegalStateTransitionException}。
     */
    public void archive() {
        requireStatusIn(ContentStatusDomainEnum.DRAFT, ContentStatusDomainEnum.PUBLISHED, "归档");
        this.status = ContentStatusDomainEnum.ARCHIVED;
    }

    /**
     * 取消归档：已归档 → 草稿；非已归档状态抛出 {@link IllegalStateTransitionException}。
     */
    public void unarchive() {
        requireStatusIn(ContentStatusDomainEnum.ARCHIVED, "取消归档");
        this.status = ContentStatusDomainEnum.DRAFT;
    }

    /** 获取可见性。 */
    public VisibilityDomainEnum getVisibility() {
        return visibility;
    }

    /** 设置可见性。 */
    public void setVisibility(VisibilityDomainEnum visibility) {
        this.visibility = visibility == null ? VisibilityDomainEnum.PRIVATE : visibility;
    }

    /** 获取封面对象存储键。 */
    public String getCoverObjectKey() {
        return coverObjectKey;
    }

    /** 设置封面对象存储键。 */
    public void setCoverObjectKey(String coverObjectKey) {
        this.coverObjectKey = coverObjectKey;
    }

    /** 获取阅读热度。 */
    public Integer getHeatScore() {
        return heatScore;
    }

    /** 设置阅读热度。 */
    public void setHeatScore(Integer heatScore) {
        this.heatScore = heatScore;
    }

    /** 获取创建幂等键。 */
    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    /** 设置创建幂等键。 */
    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    /** 获取内容指纹。 */
    public String getContentHash() {
        return contentHash;
    }

    /** 设置内容指纹。 */
    public void setContentHash(String contentHash) {
        this.contentHash = contentHash;
    }

    /** 增加阅读热度。 */
    public void incrementHeatScore() {
        this.heatScore = (this.heatScore == null ? 0 : this.heatScore) + 1;
    }

    /** 获取标签标识列表。 */
    public List<String> getTagIds() {
        return tagIds;
    }

    /** 设置标签标识列表。 */
    public void setTagIds(List<String> tagIds) {
        this.tagIds = normalizeTagIds(tagIds);
    }

    private List<String> normalizeTagIds(List<String> tagIds) {
        if (tagIds == null) {
            return List.of();
        }
        return tagIds.stream().filter(Objects::nonNull).distinct().toList();
    }

    private void requireStatusIn(ContentStatusDomainEnum expected1, String action) {
        requireStatusIn(new ContentStatusDomainEnum[]{ expected1 }, action);
    }

    private void requireStatusIn(ContentStatusDomainEnum expected1, ContentStatusDomainEnum expected2, String action) {
        requireStatusIn(new ContentStatusDomainEnum[]{ expected1, expected2 }, action);
    }

    private void requireStatusIn(ContentStatusDomainEnum[] allowedFrom, String action) {
        for (ContentStatusDomainEnum s : allowedFrom) {
            if (this.status == s) {
                return;
            }
        }
        throw new IllegalStateTransitionException(
                String.format("非法状态迁移：%s 当前状态 %s 不允许执行 %s 操作", getId().getValue(), this.status, action));
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    private <T> T requireNotNull(T value, String message) {
        if (value == null) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

}
