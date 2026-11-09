package com.drizzlepal.domains.content.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO;

@TableName("content_attachment")
public class ContentAttachmentInfraDataObj extends BaseDO implements InfrastructureDataObject {

    /** 主键 ID。 */
    @TableId(value = "id", type = IdType.INPUT)
    private String id;

    /** 所属内容 ID。 */
    private String contentId;

    /** 对象存储键。 */
    private String objectKey;

    /** 文件名。 */
    private String fileName;

    /** MIME 类型。 */
    private String mimeType;

    /** 文件大小（字节）。 */
    private Long sizeBytes;

    /** 附件类型。 */
    private String kind;

    /** 宽度（图片类附件）。 */
    private Integer width;

    /** 高度（图片类附件）。 */
    private Integer height;

    /** 提取的文本内容。 */
    private String extractedText;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 是否已归档。 */
    private Boolean archived;

    /** 归档时间。 */
    private LocalDateTime archivedAt;

    /** 彻底删除时限。 */
    private LocalDateTime purgeAt;

    /** 获取主键 ID。 */
    public String getId() {
        return id;
    }

    /** 设置主键 ID。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取所属内容 ID。 */
    public String getContentId() {
        return contentId;
    }

    /** 设置所属内容 ID。 */
    public void setContentId(String contentId) {
        this.contentId = contentId;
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

    /** 获取MIME 类型。 */
    public String getMimeType() {
        return mimeType;
    }

    /** 设置MIME 类型。 */
    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    /** 获取文件大小（字节）。 */
    public Long getSizeBytes() {
        return sizeBytes;
    }

    /** 设置文件大小（字节）。 */
    public void setSizeBytes(Long sizeBytes) {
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

    /** 获取宽度（图片类附件）。 */
    public Integer getWidth() {
        return width;
    }

    /** 设置宽度（图片类附件）。 */
    public void setWidth(Integer width) {
        this.width = width;
    }

    /** 获取高度（图片类附件）。 */
    public Integer getHeight() {
        return height;
    }

    /** 设置高度（图片类附件）。 */
    public void setHeight(Integer height) {
        this.height = height;
    }

    /** 获取提取的文本内容。 */
    public String getExtractedText() {
        return extractedText;
    }

    /** 设置提取的文本内容。 */
    public void setExtractedText(String extractedText) {
        this.extractedText = extractedText;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 设置创建时间。 */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /** 获取是否已归档。 */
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

    /** 获取彻底删除时限。 */
    public LocalDateTime getPurgeAt() {
        return purgeAt;
    }

    /** 设置彻底删除时限。 */
    public void setPurgeAt(LocalDateTime purgeAt) {
        this.purgeAt = purgeAt;
    }

}
