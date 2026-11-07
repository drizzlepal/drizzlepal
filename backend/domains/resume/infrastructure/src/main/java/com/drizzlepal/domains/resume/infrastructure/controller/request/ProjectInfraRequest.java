package com.drizzlepal.domains.resume.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import jakarta.validation.constraints.NotBlank;

/** 创建/更新项目经历请求（create 与 update 字段一致）。 */
public class ProjectInfraRequest implements InfrastructureRequest {

    /**
     * 项目名称。
     */
    @NotBlank
    private String name;

    /**
     * 所属组织。
     */
    private String organization;

    /**
     * 担任角色。
     */
    private String role;

    /**
     * 开始时间（yyyy-MM）。
     */
    private String startDate;

    /**
     * 结束时间（yyyy-MM，可空表示至今）。
     */
    private String endDate;

    /**
     * 技术栈。
     */
    private String techStack;

    /**
     * 项目亮点。
     */
    private String highlights;

    /**
     * 项目描述。
     */
    private String description;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getOrganization() {
        return organization;
    }

    public void setOrganization(String organization) {
        this.organization = organization;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStartDate() {
        return startDate;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }

    public String getTechStack() {
        return techStack;
    }

    public void setTechStack(String techStack) {
        this.techStack = techStack;
    }

    public String getHighlights() {
        return highlights;
    }

    public void setHighlights(String highlights) {
        this.highlights = highlights;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

}
