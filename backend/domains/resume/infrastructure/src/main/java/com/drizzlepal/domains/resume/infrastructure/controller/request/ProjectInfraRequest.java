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

    /** 获取项目名称。 */
    public String getName() {
        return name;
    }

    /** 设置项目名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取所属组织。 */
    public String getOrganization() {
        return organization;
    }

    /** 设置所属组织。 */
    public void setOrganization(String organization) {
        this.organization = organization;
    }

    /** 获取担任角色。 */
    public String getRole() {
        return role;
    }

    /** 设置担任角色。 */
    public void setRole(String role) {
        this.role = role;
    }

    /** 获取开始时间（yyyy-MM）。 */
    public String getStartDate() {
        return startDate;
    }

    /** 设置开始时间（yyyy-MM）。 */
    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    /** 获取结束时间（yyyy-MM，可空表示至今）。 */
    public String getEndDate() {
        return endDate;
    }

    /** 设置结束时间（yyyy-MM，可空表示至今）。 */
    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }

    /** 获取技术栈。 */
    public String getTechStack() {
        return techStack;
    }

    /** 设置技术栈。 */
    public void setTechStack(String techStack) {
        this.techStack = techStack;
    }

    /** 获取项目亮点。 */
    public String getHighlights() {
        return highlights;
    }

    /** 设置项目亮点。 */
    public void setHighlights(String highlights) {
        this.highlights = highlights;
    }

    /** 获取项目描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置项目描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

}
