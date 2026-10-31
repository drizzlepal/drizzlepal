package com.drizzlepal.domains.resume.infrastructure.controller.response;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 项目经历响应。 */
public class ProjectInfraResult implements InfrastructureResponse {

    private final String id;

    private final String name;

    private final String organization;

    private final String role;

    private final String startDate;

    private final String endDate;

    private final String techStack;

    private final String highlights;

    private final String description;

    private final LocalDateTime createdAt;

    /**
     * 构造项目经历响应。
     *
     * @param id
     *        项目经历 ID
     * @param name
     *        项目名称
     * @param organization
     *        所属组织
     * @param role
     *        担任角色
     * @param startDate
     *        开始时间（yyyy-MM）
     * @param endDate
     *        结束时间（yyyy-MM，可空表示至今）
     * @param techStack
     *        技术栈
     * @param highlights
     *        亮点
     * @param description
     *        描述
     * @param createdAt
     *        创建时间
     */
    public ProjectInfraResult(String id, String name, String organization, String role, String startDate,
            String endDate, String techStack, String highlights, String description, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.organization = organization;
        this.role = role;
        this.startDate = startDate;
        this.endDate = endDate;
        this.techStack = techStack;
        this.highlights = highlights;
        this.description = description;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getOrganization() {
        return organization;
    }

    public String getRole() {
        return role;
    }

    public String getStartDate() {
        return startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public String getTechStack() {
        return techStack;
    }

    public String getHighlights() {
        return highlights;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

}
