package com.drizzlepal.domains.content.domain.model.valueobject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.content.domain.model.enums.ContentAttachmentKindDomainEnum;
import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 内容附件元数据。 */
public final class ContentAttachmentDomainValueObj extends AbstractDomainValueObject {

    /**
     * 附件标识
     */
    private final String id;

    /**
     * 所属内容标识
     */
    private final String contentId;

    /**
     * 对象存储键
     */
    private final String objectKey;

    /**
     * 文件名
     */
    private final String fileName;

    /**
     * MIME 类型
     */
    private final String mimeType;

    /**
     * 文件大小（字节）
     */
    private final long sizeBytes;

    /**
     * 附件类型
     */
    private final ContentAttachmentKindDomainEnum kind;

    /**
     * 图片宽度，非图片时为 null
     */
    private final Integer width;

    /**
     * 图片高度，非图片时为 null
     */
    private final Integer height;

    /**
     * 提取的文本内容，无可提取文本时为 null
     */
    private final String extractedText;

    /**
     * 创建时间
     */
    private final LocalDateTime createdAt;

    /**
     * 是否已归档（被正文解除引用后标记，30 天内可恢复）
     */
    private final Boolean archived;

    /**
     * 归档时间
     */
    private final LocalDateTime archivedAt;

    /**
     * 归档后的彻底删除时限（归档后 30 天，超时将被后台定时任务物理删除）
     */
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

    /** 获取附件标识。 */
    public String getId() {
        return id;
    }

    /** 获取所属内容标识。 */
    public String getContentId() {
        return contentId;
    }

    /** 获取对象存储键。 */
    public String getObjectKey() {
        return objectKey;
    }

    /** 获取文件名。 */
    public String getFileName() {
        return fileName;
    }

    /** 获取 MIME 类型。 */
    public String getMimeType() {
        return mimeType;
    }

    /** 获取文件大小（字节）。 */
    public long getSizeBytes() {
        return sizeBytes;
    }

    /** 获取附件类型。 */
    public ContentAttachmentKindDomainEnum getKind() {
        return kind;
    }

    /** 获取图片宽度，非图片时为 null。 */
    public Integer getWidth() {
        return width;
    }

    /** 获取图片高度，非图片时为 null。 */
    public Integer getHeight() {
        return height;
    }

    /** 获取提取的文本内容，无可提取文本时为 null。 */
    public String getExtractedText() {
        return extractedText;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 是否已归档。 */
    public Boolean getArchived() {
        return archived;
    }

    /** 获取归档时间。 */
    public LocalDateTime getArchivedAt() {
        return archivedAt;
    }

    /** 获取归档后的彻底删除时限。 */
    public LocalDateTime getPurgeAt() {
        return purgeAt;
    }

}
