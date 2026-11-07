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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getBodyFormat() {
        return bodyFormat;
    }

    public void setBodyFormat(String bodyFormat) {
        this.bodyFormat = bodyFormat;
    }

    public List<String> getSkillIds() {
        return skillIds;
    }

    public void setSkillIds(List<String> skillIds) {
        this.skillIds = skillIds;
    }

}
