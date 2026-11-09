package com.drizzlepal.domains.resume.infrastructure.controller.request;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import jakarta.validation.constraints.NotBlank;

/** 创建/更新知识条目请求（create 与 update 字段一致）。 */
public class KnowledgeInfraRequest implements InfrastructureRequest {

    /**
     * 知识条目标题。
     */
    @NotBlank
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
     * 正文格式。
     */
    private String bodyFormat;

    /**
     * 关联技能 ID 列表。
     */
    private List<String> skillIds;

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

    /** 获取正文格式。 */
    public String getBodyFormat() {
        return bodyFormat;
    }

    /** 设置正文格式。 */
    public void setBodyFormat(String bodyFormat) {
        this.bodyFormat = bodyFormat;
    }

    /** 获取关联技能 ID 列表。 */
    public List<String> getSkillIds() {
        return skillIds;
    }

    /** 设置关联技能 ID 列表。 */
    public void setSkillIds(List<String> skillIds) {
        this.skillIds = skillIds;
    }

}
