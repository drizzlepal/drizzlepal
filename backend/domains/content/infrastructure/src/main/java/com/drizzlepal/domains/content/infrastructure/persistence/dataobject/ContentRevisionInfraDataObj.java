package com.drizzlepal.domains.content.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO;

@TableName("content_revision")
public class ContentRevisionInfraDataObj extends BaseDO implements InfrastructureDataObject {

    /** 主键 ID。 */
    @TableId(value = "id", type = IdType.INPUT)
    private String id;

    /** 所属内容 ID。 */
    private String contentId;

    /** 修订版本号。 */
    private Integer revNo;

    /** 标题。 */
    private String title;

    /** 摘要。 */
    private String summary;

    /** 正文。 */
    private String body;

    /** 变更说明。 */
    private String changeNote;

    /** 更新人。 */
    private String updatedBy;

    /** 创建时间。 */
    private LocalDateTime createdAt;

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

    /** 获取修订版本号。 */
    public Integer getRevNo() {
        return revNo;
    }

    /** 设置修订版本号。 */
    public void setRevNo(Integer revNo) {
        this.revNo = revNo;
    }

    /** 获取标题。 */
    public String getTitle() {
        return title;
    }

    /** 设置标题。 */
    public void setTitle(String title) {
        this.title = title;
    }

    /** 获取摘要。 */
    public String getSummary() {
        return summary;
    }

    /** 设置摘要。 */
    public void setSummary(String summary) {
        this.summary = summary;
    }

    /** 获取正文。 */
    public String getBody() {
        return body;
    }

    /** 设置正文。 */
    public void setBody(String body) {
        this.body = body;
    }

    /** 获取变更说明。 */
    public String getChangeNote() {
        return changeNote;
    }

    /** 设置变更说明。 */
    public void setChangeNote(String changeNote) {
        this.changeNote = changeNote;
    }

    /** 获取更新人。 */
    public String getUpdatedBy() {
        return updatedBy;
    }

    /** 设置更新人。 */
    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 设置创建时间。 */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
