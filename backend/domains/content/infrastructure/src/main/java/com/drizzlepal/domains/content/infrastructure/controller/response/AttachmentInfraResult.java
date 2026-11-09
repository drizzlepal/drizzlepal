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

    /** 构造内容附件响应（含归档状态与彻底删除时限）。 */
    public AttachmentInfraResult(String id, String contentId, String fileName, String mimeType, long sizeBytes,
            String kind, String url) {
        this(id, contentId, fileName, mimeType, sizeBytes, kind, url, false, null, null, null, null);
    }

    /** 构造内容附件响应（含归档状态与彻底删除时限）。 */
    public AttachmentInfraResult(String id, String contentId, String fileName, String mimeType, long sizeBytes,
            String kind, String url, Boolean archived, LocalDateTime archivedAt, LocalDateTime purgeAt) {
        this(id, contentId, fileName, mimeType, sizeBytes, kind, url, archived, archivedAt, purgeAt, null, null);
    }

    /** 构造内容附件响应（含归档状态与彻底删除时限）。 */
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

    /** 获取附件 ID。 */
    public String getId() {
        return id;
    }

    /** 获取所属内容 ID。 */
    public String getContentId() {
        return contentId;
    }

    /** 获取文件名。 */
    public String getFileName() {
        return fileName;
    }

    /** 获取MIME 类型。 */
    public String getMimeType() {
        return mimeType;
    }

    /** 获取文件大小（字节）。 */
    public long getSizeBytes() {
        return sizeBytes;
    }

    /** 获取附件类型。 */
    public String getKind() {
        return kind;
    }

    /** 获取附件访问 URL。 */
    public String getUrl() {
        return url;
    }

    /** 获取是否已归档。 */
    public Boolean getArchived() {
        return archived;
    }

    /** 获取归档时间。 */
    public LocalDateTime getArchivedAt() {
        return archivedAt;
    }

    /** 获取彻底删除时限（归档后超过此时间点将被物理删除）。 */
    public LocalDateTime getPurgeAt() {
        return purgeAt;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 获取关联内容标题。 */
    public String getContentTitle() {
        return contentTitle;
    }

}
