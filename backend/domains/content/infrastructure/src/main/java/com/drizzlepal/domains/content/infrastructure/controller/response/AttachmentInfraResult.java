package com.drizzlepal.domains.content.infrastructure.controller.response;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 内容附件响应（含归档状态与彻底删除时限）。 */
public class AttachmentInfraResult implements InfrastructureResponse {

    /** 附件 ID。 */
    private final String id;

    /** 所属内容 ID。 */
    private final String contentId;

    /** 文件名。 */
    private final String fileName;

    /** MIME 类型。 */
    private final String mimeType;

    /** 文件大小（字节）。 */
    private final long sizeBytes;

    /** 附件类型。 */
    private final String kind;

    /** 附件访问 URL。 */
    private final String url;

    /** 是否已归档。 */
    private final Boolean archived;

    /** 归档时间。 */
    private final LocalDateTime archivedAt;

    /** 彻底删除时限（归档后超过此时间点将被物理删除）。 */
    private final LocalDateTime purgeAt;

    /** 创建时间。 */
    private final LocalDateTime createdAt;

    /** 关联内容标题。 */
    private final String contentTitle;

    public AttachmentInfraResult(String id, String contentId, String fileName, String mimeType, long sizeBytes,
            String kind, String url) {
        this(id, contentId, fileName, mimeType, sizeBytes, kind, url, false, null, null, null, null);
    }

    public AttachmentInfraResult(String id, String contentId, String fileName, String mimeType, long sizeBytes,
            String kind, String url, Boolean archived, LocalDateTime archivedAt, LocalDateTime purgeAt) {
        this(id, contentId, fileName, mimeType, sizeBytes, kind, url, archived, archivedAt, purgeAt, null, null);
    }

    public AttachmentInfraResult(String id, String contentId, String fileName, String mimeType, long sizeBytes,
            String kind, String url, Boolean archived, LocalDateTime archivedAt, LocalDateTime purgeAt,
            LocalDateTime createdAt) {
        this(id, contentId, fileName, mimeType, sizeBytes, kind, url, archived, archivedAt, purgeAt, createdAt, null);
    }

    /**
     * 完整构造：11 参基础信息之外再补关联内容标题（附件管理列表展示用）。
     */
    public AttachmentInfraResult(String id, String contentId, String fileName, String mimeType, long sizeBytes,
            String kind, String url, Boolean archived, LocalDateTime archivedAt, LocalDateTime purgeAt,
            LocalDateTime createdAt, String contentTitle) {
        this.id = id;
        this.contentId = contentId;
        this.fileName = fileName;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
        this.kind = kind;
        this.url = url;
        this.archived = archived;
        this.archivedAt = archivedAt;
        this.purgeAt = purgeAt;
        this.createdAt = createdAt;
        this.contentTitle = contentTitle;
    }

    public String getId() {
        return id;
    }

    public String getContentId() {
        return contentId;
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

    public String getKind() {
        return kind;
    }

    public String getUrl() {
        return url;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getContentTitle() {
        return contentTitle;
    }

}
