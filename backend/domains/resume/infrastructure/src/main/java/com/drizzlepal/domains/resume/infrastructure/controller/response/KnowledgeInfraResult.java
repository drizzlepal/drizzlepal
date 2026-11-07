package com.drizzlepal.domains.resume.infrastructure.controller.response;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 知识条目响应。 */
public class KnowledgeInfraResult implements InfrastructureResponse {

    /**
     * 知识条目 ID。
     */
    private final String id;

    /**
     * 标题。
     */
    private final String title;

    /**
     * 摘要。
     */
    private final String summary;

    /**
     * 正文。
     */
    private final String body;

    /**
     * 正文格式。
     */
    private final String bodyFormat;

    /**
     * 关联技能 ID 列表。
     */
    private final List<String> skillIds;

    /**
     * 创建时间。
     */
    private final LocalDateTime createdAt;

    /**
     * 构造知识条目响应。
     *
     * @param id
     *        知识条目 ID
     * @param title
     *        标题
     * @param summary
     *        摘要
     * @param body
     *        正文
     * @param bodyFormat
     *        正文格式
     * @param skillIds
     *        关联技能 ID 列表
     * @param createdAt
     *        创建时间
     */
    public KnowledgeInfraResult(String id, String title, String summary, String body, String bodyFormat,
            List<String> skillIds, LocalDateTime createdAt) {
        this.id = id;
        this.title = title;
        this.summary = summary;
        this.body = body;
        this.bodyFormat = bodyFormat;
        this.skillIds = skillIds;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getSummary() {
        return summary;
    }

    public String getBody() {
        return body;
    }

    public String getBodyFormat() {
        return bodyFormat;
    }

    public List<String> getSkillIds() {
        return skillIds;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

}
