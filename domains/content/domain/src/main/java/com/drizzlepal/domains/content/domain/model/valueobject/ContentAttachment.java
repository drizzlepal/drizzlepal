package com.drizzlepal.domains.content.domain.model.valueobject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.content.domain.model.enums.ContentAttachmentKind;
import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 内容附件元数据。 */
public final class ContentAttachment extends AbstractDomainValueObject {

    private final String id;

    private final String contentId;

    private final String objectKey;

    private final String fileName;

    private final String mimeType;

    private final long sizeBytes;

    private final ContentAttachmentKind kind;

    private final Integer width;

    private final Integer height;

    private final String extractedText;

    private final LocalDateTime createdAt;

    public ContentAttachment(String id, String contentId, String objectKey, String fileName, String mimeType,
            long sizeBytes, ContentAttachmentKind kind, Integer width, Integer height, String extractedText,
            LocalDateTime createdAt) {
        this.id = id;
        this.contentId = contentId;
        this.objectKey = objectKey;
        this.fileName = fileName;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
        this.kind = kind;
        this.width = width;
        this.height = height;
        this.extractedText = extractedText;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getContentId() {
        return contentId;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public String getFileName() {
        return fileName;
    }

    public String getMimeType() {
        return mimeType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public ContentAttachmentKind getKind() {
        return kind;
    }

    public Integer getWidth() {
        return width;
    }

    public Integer getHeight() {
        return height;
    }

    public String getExtractedText() {
        return extractedText;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

}
