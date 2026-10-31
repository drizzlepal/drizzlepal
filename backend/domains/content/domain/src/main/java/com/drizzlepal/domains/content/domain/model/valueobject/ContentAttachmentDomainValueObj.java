package com.drizzlepal.domains.content.domain.model.valueobject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.content.domain.model.enums.ContentAttachmentKindDomainEnum;
import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 内容附件元数据。 */
public final class ContentAttachmentDomainValueObj extends AbstractDomainValueObject {

    private final String id;

    private final String contentId;

    private final String objectKey;

    private final String fileName;

    private final String mimeType;

    private final long sizeBytes;

    private final ContentAttachmentKindDomainEnum kind;

    private final Integer width;

    private final Integer height;

    private final String extractedText;

    private final LocalDateTime createdAt;

    private final Boolean archived;

    private final LocalDateTime archivedAt;

    private final LocalDateTime purgeAt;

    /**
     * 构造内容附件元数据。
     *
     * @param id
     *        附件标识
     * @param contentId
     *        所属内容标识
     * @param objectKey
     *        对象存储键
     * @param fileName
     *        文件名
     * @param mimeType
     *        MIME 类型
     * @param sizeBytes
     *        文件大小（字节）
     * @param kind
     *        附件类型
     * @param width
     *        图片宽度，非图片时为 null
     * @param height
     *        图片高度，非图片时为 null
     * @param extractedText
     *        提取的文本内容，无可提取文本时为 null
     * @param createdAt
     *        创建时间
     * @param archived
     *        是否已归档（被正文解除引用后标记，30 天内可恢复）
     * @param archivedAt
     *        归档时间
     * @param purgeAt
     *        归档后的彻底删除时限（归档后 30 天，超时将被后台定时任务物理删除）
     */
    public ContentAttachmentDomainValueObj(String id, String contentId, String objectKey, String fileName,
            String mimeType, long sizeBytes, ContentAttachmentKindDomainEnum kind, Integer width, Integer height,
            String extractedText, LocalDateTime createdAt, Boolean archived, LocalDateTime archivedAt,
            LocalDateTime purgeAt) {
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
        this.archived = archived;
        this.archivedAt = archivedAt;
        this.purgeAt = purgeAt;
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

    public ContentAttachmentKindDomainEnum getKind() {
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

    public Boolean getArchived() {
        return archived;
    }

    public LocalDateTime getArchivedAt() {
        return archivedAt;
    }

    public LocalDateTime getPurgeAt() {
        return purgeAt;
    }

}
