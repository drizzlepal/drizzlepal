package com.drizzlepal.domains.content.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

@TableName("content.content")
public class ContentInfraDataObj extends BaseAuditDO {

    /** 属主 ID。 */
    private String ownerId;

    /** 内容类型。 */
    private String type;

    /** 标题。 */
    private String title;

    /** 摘要。 */
    private String summary;

    /** 正文格式。 */
    private String bodyFormat;

    /** 正文。 */
    private String body;

    /** 状态。 */
    private String status;

    /** 可见性。 */
    private String visibility;

    /** 封面对象键。 */
    private String coverObjectKey;

    /** 阅读热度（GET /api/contents/{id} 命中时自增，供公开列表按热度排序）。 */
    private Integer heatScore;

    /** 创建幂等键：同一属主下相同键重复提交时复用已创建内容。 */
    private String idempotencyKey;

    /** 内容指纹：短时间窗口内相同属主、相同指纹的重复提交复用已创建内容。 */
    private String contentHash;

    /** 获取属主 ID。 */
    public String getOwnerId() {
        return ownerId;
    }

    /** 设置属主 ID。 */
    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    /** 获取内容类型。 */
    public String getType() {
        return type;
    }

    /** 设置内容类型。 */
    public void setType(String type) {
        this.type = type;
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

    /** 获取正文格式。 */
    public String getBodyFormat() {
        return bodyFormat;
    }

    /** 设置正文格式。 */
    public void setBodyFormat(String bodyFormat) {
        this.bodyFormat = bodyFormat;
    }

    /** 获取正文。 */
    public String getBody() {
        return body;
    }

    /** 设置正文。 */
    public void setBody(String body) {
        this.body = body;
    }

    /** 获取状态。 */
    public String getStatus() {
        return status;
    }

    /** 设置状态。 */
    public void setStatus(String status) {
        this.status = status;
    }

    /** 获取可见性。 */
    public String getVisibility() {
        return visibility;
    }

    /** 设置可见性。 */
    public void setVisibility(String visibility) {
        this.visibility = visibility;
    }

    /** 获取封面对象键。 */
    public String getCoverObjectKey() {
        return coverObjectKey;
    }

    /** 设置封面对象键。 */
    public void setCoverObjectKey(String coverObjectKey) {
        this.coverObjectKey = coverObjectKey;
    }

    /** 获取阅读热度（GET /api/contents/{id} 命中时自增，供公开列表按热度排序）。 */
    public Integer getHeatScore() {
        return heatScore;
    }

    /** 设置阅读热度（GET /api/contents/{id} 命中时自增，供公开列表按热度排序）。 */
    public void setHeatScore(Integer heatScore) {
        this.heatScore = heatScore;
    }

    /** 获取创建幂等键。 */
    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    /** 设置创建幂等键。 */
    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    /** 获取内容指纹。 */
    public String getContentHash() {
        return contentHash;
    }

    /** 设置内容指纹。 */
    public void setContentHash(String contentHash) {
        this.contentHash = contentHash;
    }
}
