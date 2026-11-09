package com.drizzlepal.domains.resume.infrastructure.controller.response;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 项目经历响应。 */
public class ProjectInfraResult implements InfrastructureResponse {

    /**
     * 项目经历 ID。
     */
    private final String id;

    /**
     * 项目名称。
     */
    private final String name;

    /**
     * 所属组织。
     */
    private final String organization;

    /**
     * 担任角色。
     */
    private final String role;

    /**
     * 开始时间（yyyy-MM）。
     */
    private final String startDate;

    /**
     * 结束时间（yyyy-MM，可空表示至今）。
     */
    private final String endDate;

    /**
     * 技术栈。
     */
    private final String techStack;

    /**
     * 亮点。
     */
    private final String highlights;

    /**
     * 描述。
     */
    private final String description;

    /**
     * 创建时间。
     */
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

    /** 获取项目经历 ID。 */
    public String getId() {
        return id;
    }

    /** 获取项目名称。 */
    public String getName() {
        return name;
    }

    /** 获取所属组织。 */
    public String getOrganization() {
        return organization;
    }

    /** 获取担任角色。 */
    public String getRole() {
        return role;
    }

    /** 获取开始时间（yyyy-MM）。 */
    public String getStartDate() {
        return startDate;
    }

    /** 获取结束时间（yyyy-MM，可空表示至今）。 */
    public String getEndDate() {
        return endDate;
    }

    /** 获取技术栈。 */
    public String getTechStack() {
        return techStack;
    }

    /** 获取亮点。 */
    public String getHighlights() {
        return highlights;
    }

    /** 获取描述。 */
    public String getDescription() {
        return description;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

}
