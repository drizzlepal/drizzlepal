package com.drizzlepal.domains.content.domain.model.aggregate;

import java.util.List;
import java.util.Objects;

import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.content.domain.model.enums.ContentStatus;
import com.drizzlepal.domains.content.domain.model.enums.ContentType;
import com.drizzlepal.domains.content.domain.model.enums.Visibility;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentId;

/** 内容聚合：笔记/文章/文档/多媒体等统一抽象，正文存原文（markdown），不做渲染。 */
public class Content extends AbstractAuditableAggregate {

    private final ContentId id;

    private final String ownerId;

    private ContentType type;

    private String title;

    private String summary;

    private String bodyFormat;

    private String body;

    private ContentStatus status;

    private Visibility visibility;

    private String coverObjectKey;

    /** 阅读热度（GET /api/contents/{id} 命中时自增，供公开列表按热度排序）。 */
    private Integer heatScore;

    private List<String> tagIds;

    public Content(ContentId id, String ownerId, ContentType type, String title, String summary, String bodyFormat,
            String body, ContentStatus status, Visibility visibility, String coverObjectKey) {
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
    public Content(ContentId id, String ownerId, ContentType type, String title, String summary, String bodyFormat,
            String body, ContentStatus status, Visibility visibility, String coverObjectKey, List<String> tagIds) {
        this.id = id;
        this.ownerId = requireText(ownerId, "内容归属用户不能为空");
        this.type = requireNotNull(type, "内容类型不能为空");
        this.title = requireText(title, "内容标题不能为空");
        this.summary = summary;
        this.bodyFormat = normalizeBodyFormat(type, bodyFormat);
        this.body = type.allowsBody() ? body : null;
        this.status = status == null ? ContentStatus.DRAFT : status;
        this.visibility = visibility == null ? Visibility.PRIVATE : visibility;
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
    private static String normalizeBodyFormat(ContentType type, String bodyFormat) {
        if (!type.allowsBody()) {
            return null;
        }
        return bodyFormat == null || bodyFormat.isBlank() ? type.getDefaultBodyFormat() : bodyFormat;
    }

    public ContentId getId() {
        return id;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public ContentType getType() {
        return type;
    }

    public void setType(ContentType type) {
        this.type = requireNotNull(type, "内容类型不能为空");
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = requireText(title, "内容标题不能为空");
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getBodyFormat() {
        return bodyFormat;
    }

    public void setBodyFormat(String bodyFormat) {
        this.bodyFormat = normalizeBodyFormat(this.type, bodyFormat);
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public ContentStatus getStatus() {
        return status;
    }

    /**
     * 发布内容：草稿 → 已发布；非草稿状态抛出 {@link IllegalStateTransitionException}。
     */
    public void publish() {
        requireStatusIn(ContentStatus.DRAFT, "发布");
        this.status = ContentStatus.PUBLISHED;
    }

    /**
     * 取消发布：已发布 → 草稿；非已发布状态抛出 {@link IllegalStateTransitionException}。
     */
    public void unpublish() {
        requireStatusIn(ContentStatus.PUBLISHED, "取消发布");
        this.status = ContentStatus.DRAFT;
    }

    /**
     * 归档内容：草稿或已发布 → 已归档；其余状态抛出 {@link IllegalStateTransitionException}。
     */
    public void archive() {
        requireStatusIn(ContentStatus.DRAFT, ContentStatus.PUBLISHED, "归档");
        this.status = ContentStatus.ARCHIVED;
    }

    /**
     * 取消归档：已归档 → 草稿；非已归档状态抛出 {@link IllegalStateTransitionException}。
     */
    public void unarchive() {
        requireStatusIn(ContentStatus.ARCHIVED, "取消归档");
        this.status = ContentStatus.DRAFT;
    }

    public Visibility getVisibility() {
        return visibility;
    }

    public void setVisibility(Visibility visibility) {
        this.visibility = visibility == null ? Visibility.PRIVATE : visibility;
    }

    public String getCoverObjectKey() {
        return coverObjectKey;
    }

    public void setCoverObjectKey(String coverObjectKey) {
        this.coverObjectKey = coverObjectKey;
    }

    public Integer getHeatScore() {
        return heatScore;
    }

    public void setHeatScore(Integer heatScore) {
        this.heatScore = heatScore;
    }

    public void incrementHeatScore() {
        this.heatScore = (this.heatScore == null ? 0 : this.heatScore) + 1;
    }

    public List<String> getTagIds() {
        return tagIds;
    }

    public void setTagIds(List<String> tagIds) {
        this.tagIds = normalizeTagIds(tagIds);
    }

    private List<String> normalizeTagIds(List<String> tagIds) {
        if (tagIds == null) {
            return List.of();
        }
        return tagIds.stream().filter(Objects::nonNull).distinct().toList();
    }

    private void requireStatusIn(ContentStatus expected1, String action) {
        requireStatusIn(new ContentStatus[]{ expected1 }, action);
    }

    private void requireStatusIn(ContentStatus expected1, ContentStatus expected2, String action) {
        requireStatusIn(new ContentStatus[]{ expected1, expected2 }, action);
    }

    private void requireStatusIn(ContentStatus[] allowedFrom, String action) {
        for (ContentStatus s : allowedFrom) {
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
