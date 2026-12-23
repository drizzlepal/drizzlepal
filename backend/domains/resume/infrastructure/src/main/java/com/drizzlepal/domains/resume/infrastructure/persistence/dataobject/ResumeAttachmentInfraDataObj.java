package com.drizzlepal.domains.resume.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

@TableName("resume.resume_attachment")
public class ResumeAttachmentInfraDataObj extends BaseAuditDO {

    /**
     * 附件标识
     */
    private String id;

    /**
     * 所属简历标识
     */
    private String resumeId;

    /**
     * 对象存储键
     */
    private String objectKey;

    /**
     * 文件名
     */
    private String fileName;

    /**
     * MIME 类型
     */
    private String mimeType;

    /**
     * 文件大小（字节）
     */
    private long sizeBytes;

    /**
     * 附件类型
     */
    private String kind;

    /**
     * 关联的 PDF 附件 ID（Word 转 PDF 后的关联）
     */
    private String pdfAttachmentId;

    /**
     * 是否已归档
     */
    private Boolean archived;

    /**
     * 归档时间
     */
    private LocalDateTime archivedAt;

    /**
     * 归档后的彻底删除时限
     */
    private LocalDateTime purgeAt;

    /** 获取附件标识。 */
    public String getId() {
        return id;
    }

    /** 设置附件标识。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取所属简历标识。 */
    public String getResumeId() {
        return resumeId;
    }

    /** 设置所属简历标识。 */
    public void setResumeId(String resumeId) {
        this.resumeId = resumeId;
    }

    /** 获取对象存储键。 */
    public String getObjectKey() {
        return objectKey;
    }

    /** 设置对象存储键。 */
    public void setObjectKey(String objectKey) {
        this.objectKey = objectKey;
    }

    /** 获取文件名。 */
    public String getFileName() {
        return fileName;
    }

    /** 设置文件名。 */
    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    /** 获取 MIME 类型。 */
    public String getMimeType() {
        return mimeType;
    }

    /** 设置 MIME 类型。 */
    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    /** 获取文件大小（字节）。 */
    public long getSizeBytes() {
        return sizeBytes;
    }

    /** 设置文件大小（字节）。 */
    public void setSizeBytes(long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    /** 获取附件类型。 */
    public String getKind() {
        return kind;
    }

    /** 设置附件类型。 */
    public void setKind(String kind) {
        this.kind = kind;
    }

    /** 获取关联的 PDF 附件 ID。 */
    public String getPdfAttachmentId() {
        return pdfAttachmentId;
    }

    /** 设置关联的 PDF 附件 ID。 */
    public void setPdfAttachmentId(String pdfAttachmentId) {
        this.pdfAttachmentId = pdfAttachmentId;
    }

    /** 是否已归档。 */
    public Boolean getArchived() {
        return archived;
    }

    /** 设置是否已归档。 */
    public void setArchived(Boolean archived) {
        this.archived = archived;
    }

    /** 获取归档时间。 */
    public LocalDateTime getArchivedAt() {
        return archivedAt;
    }

    /** 设置归档时间。 */
    public void setArchivedAt(LocalDateTime archivedAt) {
        this.archivedAt = archivedAt;
    }

    /** 获取归档后的彻底删除时限。 */
    public LocalDateTime getPurgeAt() {
        return purgeAt;
    }

    /** 设置归档后的彻底删除时限。 */
    public void setPurgeAt(LocalDateTime purgeAt) {
        this.purgeAt = purgeAt;
    }

}