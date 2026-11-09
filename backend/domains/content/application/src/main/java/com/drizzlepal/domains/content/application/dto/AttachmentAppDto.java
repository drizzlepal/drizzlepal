package com.drizzlepal.domains.content.application.dto;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 内容附件结果（含对象存储预签名访问链接）。 */
public class AttachmentAppDto implements ApplicationDto {

    /** 附件ID。 */
    private final String id;

    /** 内容ID。 */
    private final String contentId;

    /** 文件名。 */
    private final String fileName;

    /** MIME类型。 */
    private final String mimeType;

    /** 文件大小（字节）。 */
    private final long sizeBytes;

    /** 附件种类。 */
    private final String kind;

    /** 预签名访问链接。 */
    private final String url;

    /** 是否已归档。 */
    private final Boolean archived;

    /** 归档时间。 */
    private final LocalDateTime archivedAt;

    /** 彻底删除时限。 */
    private final LocalDateTime purgeAt;

    /** 记录创建时间。 */
    private final LocalDateTime createdAt;

    /** 关联内容标题。 */
    private final String contentTitle;

    /**
     * 构造内容附件结果。
     *
     * @param id
     *        附件ID
     * @param contentId
     *        内容ID
     * @param fileName
     *        文件名
     * @param mimeType
     *        MIME类型
     * @param sizeBytes
     *        文件大小（字节）
     * @param kind
     *        附件种类
     * @param url
     *        预签名访问链接
     * @param archived
     *        是否已归档
     * @param archivedAt
     *        归档时间
     * @param purgeAt
     *        彻底删除时限
     */
    public AttachmentAppDto(String id, String contentId, String fileName, String mimeType, long sizeBytes, String kind,
            String url, Boolean archived, LocalDateTime archivedAt, LocalDateTime purgeAt) {
        this(id, contentId, fileName, mimeType, sizeBytes, kind, url, archived, archivedAt, purgeAt, null, null);
    }

    /** 构造内容附件结果（含对象存储预签名访问链接）。 */
    public AttachmentAppDto(String id, String contentId, String fileName, String mimeType, long sizeBytes, String kind,
            String url, Boolean archived, LocalDateTime archivedAt, LocalDateTime purgeAt, LocalDateTime createdAt) {
        this(id, contentId, fileName, mimeType, sizeBytes, kind, url, archived, archivedAt, purgeAt, createdAt, null);
    }

    /**
     * 完整构造：10 参基础信息之外补记录创建时间与关联内容标题（含内容标题的委托入口）。
     */
    public AttachmentAppDto(String id, String contentId, String fileName, String mimeType, long sizeBytes, String kind,
            String url, Boolean archived, LocalDateTime archivedAt, LocalDateTime purgeAt, LocalDateTime createdAt,
            String contentTitle) {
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

    /** 获取附件ID。 */
    public String getId() {
        return id;
    }

    /** 获取内容ID。 */
    public String getContentId() {
        return contentId;
    }

    /** 获取文件名。 */
    public String getFileName() {
        return fileName;
    }

    /** 获取MIME类型。 */
    public String getMimeType() {
        return mimeType;
    }

    /** 获取文件大小（字节）。 */
    public long getSizeBytes() {
        return sizeBytes;
    }

    /** 获取附件种类。 */
    public String getKind() {
        return kind;
    }

    /** 获取预签名访问链接。 */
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

    /** 获取彻底删除时限。 */
    public LocalDateTime getPurgeAt() {
        return purgeAt;
    }

    /** 获取记录创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 获取关联内容标题。 */
    public String getContentTitle() {
        return contentTitle;
    }

}
