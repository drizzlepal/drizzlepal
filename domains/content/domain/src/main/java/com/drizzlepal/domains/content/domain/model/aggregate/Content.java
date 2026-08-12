package com.drizzlepal.domains.content.domain.model.aggregate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import com.drizzlepal.domains.content.domain.model.enums.ContentStatus;
import com.drizzlepal.domains.content.domain.model.enums.ContentType;
import com.drizzlepal.domains.content.domain.model.enums.Visibility;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentId;

/** 内容聚合：笔记/文章/文档/多媒体等统一抽象，正文存原文（markdown），不做渲染。 */
public class Content {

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

    private List<String> tagIds;

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 更新人
     */
    private String updatedBy;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public Content(ContentId id, String ownerId, ContentType type, String title, String summary, String bodyFormat,
            String body, ContentStatus status, Visibility visibility, String coverObjectKey) {
        this(id, ownerId, type, title, summary, bodyFormat, body, status, visibility, coverObjectKey, List.of());
    }

    public Content(ContentId id, String ownerId, ContentType type, String title, String summary, String bodyFormat,
            String body, ContentStatus status, Visibility visibility, String coverObjectKey, List<String> tagIds) {
        this.id = id;
        this.ownerId = requireText(ownerId, "内容归属用户不能为空");
        this.type = requireNotNull(type, "内容类型不能为空");
        this.title = requireText(title, "内容标题不能为空");
        this.summary = summary;
        this.bodyFormat = bodyFormat == null || bodyFormat.isBlank() ? "MARKDOWN" : bodyFormat;
        this.body = body;
        this.status = status == null ? ContentStatus.DRAFT : status;
        this.visibility = visibility == null ? Visibility.PRIVATE : visibility;
        this.coverObjectKey = coverObjectKey;
        this.tagIds = normalizeTagIds(tagIds);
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
        this.bodyFormat = bodyFormat == null || bodyFormat.isBlank() ? "MARKDOWN" : bodyFormat;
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

    public void setStatus(ContentStatus status) {
        this.status = status == null ? ContentStatus.DRAFT : status;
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

    public List<String> getTagIds() {
        return tagIds;
    }

    public void setTagIds(List<String> tagIds) {
        this.tagIds = normalizeTagIds(tagIds);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    private List<String> normalizeTagIds(List<String> tagIds) {
        if (tagIds == null) {
            return List.of();
        }
        return tagIds.stream().filter(Objects::nonNull).distinct().toList();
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
