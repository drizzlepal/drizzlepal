package com.drizzlepal.domains.content.infrastructure.controller.dto;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureResponse;

import java.time.LocalDateTime;
import java.util.List;

public class ContentResponse implements InfrastructureResponse {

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
    private final List<ContentTagResponse> tags;
    private final List<AttachmentResponse> attachments;
    private final ContentHighlightResponse highlight;
    private final String createdBy;
    private final String updatedBy;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public ContentResponse(String id, String ownerId, String type, String title, String summary, String bodyFormat,
            String body, String status, String visibility, String coverObjectKey, List<ContentTagResponse> tags,
            List<AttachmentResponse> attachments, ContentHighlightResponse highlight, String createdBy,
            String updatedBy, LocalDateTime createdAt, LocalDateTime updatedAt) {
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

    public List<ContentTagResponse> getTags() {
        return tags;
    }

    public List<AttachmentResponse> getAttachments() {
        return attachments;
    }

    public ContentHighlightResponse getHighlight() {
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
