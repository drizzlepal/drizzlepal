package com.drizzlepal.domains.resume.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 知识条目数据对象。 */
@TableName("knowledge_entry")
public class KnowledgeEntryInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /**
     * 拥有者用户 ID。
     */
    private String ownerId;

    /**
     * 知识条目标题。
     */
    private String title;

    /**
     * 知识条目摘要。
     */
    private String summary;

    /**
     * 知识条目正文内容。
     */
    private String body;

    /**
     * 正文格式（如 markdown/plaintext）。
     */
    private String bodyFormat;

    /** 获取拥有者用户 ID。 */
    public String getOwnerId() {
        return ownerId;
    }

    /** 设置拥有者用户 ID。 */
    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    /** 获取知识条目标题。 */
    public String getTitle() {
        return title;
    }

    /** 设置知识条目标题。 */
    public void setTitle(String title) {
        this.title = title;
    }

    /** 获取知识条目摘要。 */
    public String getSummary() {
        return summary;
    }

    /** 设置知识条目摘要。 */
    public void setSummary(String summary) {
        this.summary = summary;
    }

    /** 获取知识条目正文内容。 */
    public String getBody() {
        return body;
    }

    /** 设置知识条目正文内容。 */
    public void setBody(String body) {
        this.body = body;
    }

    /** 获取正文格式（如 markdown/plaintext）。 */
    public String getBodyFormat() {
        return bodyFormat;
    }

    /** 设置正文格式（如 markdown/plaintext）。 */
    public void setBodyFormat(String bodyFormat) {
        this.bodyFormat = bodyFormat;
    }

}
