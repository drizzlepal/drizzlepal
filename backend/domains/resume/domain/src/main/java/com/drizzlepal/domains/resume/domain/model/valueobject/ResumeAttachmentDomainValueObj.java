package com.drizzlepal.domains.resume.domain.model.valueobject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.resume.domain.model.enums.ResumeAttachmentKindDomainEnum;
import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 简历附件元数据。 */
public final class ResumeAttachmentDomainValueObj extends AbstractDomainValueObject {

    /**
     * 附件标识
     */
    private final String id;

    /**
     * 所属简历标识
     */
    private final String resumeId;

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
    private final ResumeAttachmentKindDomainEnum kind;

    /**
     * 关联的 PDF 附件 ID（Word 转 PDF 后的关联）
     */
    private final String pdfAttachmentId;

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
     * 构造简历附件元数据。
     *
     * @param id                 附件标识
     * @param resumeId           所属简历标识
     * @param objectKey          对象存储键
     * @param fileName           文件名
     * @param mimeType           MIME 类型
     * @param sizeBytes          文件大小（字节）
     * @param kind               附件类型
     * @param pdfAttachmentId    关联的 PDF 附件 ID（Word 转 PDF 后的关联）
     * @param createdAt          创建时间
     * @param archived           是否已归档
     * @param archivedAt         归档时间
     * @param purgeAt            归档后的彻底删除时限
     */
    public ResumeAttachmentDomainValueObj(String id, String resumeId, String objectKey, String fileName,
            String mimeType, long sizeBytes, ResumeAttachmentKindDomainEnum kind, String pdfAttachmentId,
            LocalDateTime createdAt, Boolean archived, LocalDateTime archivedAt, LocalDateTime purgeAt) {
        this.id = id;
        this.resumeId = resumeId;
        this.objectKey = objectKey;
        this.fileName = fileName;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
        this.kind = kind;
        this.pdfAttachmentId = pdfAttachmentId;
        this.createdAt = createdAt;
        this.archived = archived;
        this.archivedAt = archivedAt;
        this.purgeAt = purgeAt;
    }

    /** 获取附件标识。 */
    public String getId() {
        return id;
    }

    /** 获取所属简历标识。 */
    public String getResumeId() {
        return resumeId;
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
    public ResumeAttachmentKindDomainEnum getKind() {
        return kind;
    }

    /** 获取关联的 PDF 附件 ID（Word 转 PDF 后的关联）。 */
    public String getPdfAttachmentId() {
        return pdfAttachmentId;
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