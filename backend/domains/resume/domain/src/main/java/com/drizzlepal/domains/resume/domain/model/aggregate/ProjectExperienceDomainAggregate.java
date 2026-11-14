package com.drizzlepal.domains.resume.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceIdDomainValueObj;

/** 项目经历聚合：个人项目/工作经历条目，起止时间按 yyyy-MM 存储，结束时间为空表示至今。 */
public class ProjectExperienceDomainAggregate extends AbstractAuditableAggregate {

    /**
     * 项目经历标识
     */
    private final ProjectExperienceIdDomainValueObj id;

    /**
     * 归属用户标识
     */
    private final String ownerId;

    /**
     * 项目名称
     */
    private String name;

    /**
     * 所属组织
     */
    private String organization;

    /**
     * 担任角色
     */
    private String role;

    /**
     * 开始时间（yyyy-MM）
     */
    private String startDate;

    /**
     * 结束时间（yyyy-MM，为空表示至今）
     */
    private String endDate;

    /**
     * 技术栈
     */
    private String techStack;

    /**
     * 亮点
     */
    private String highlights;

    /**
     * 描述
     */
    private String description;

    /**
     * 构造项目经历聚合。
     *
     * @param id
     *        项目经历标识
     * @param ownerId
     *        归属用户标识
     * @param name
     *        项目名称
     * @param organization
     *        所属组织
     * @param role
     *        担任角色
     * @param startDate
     *        开始时间（yyyy-MM）
     * @param endDate
     *        结束时间（yyyy-MM，为空表示至今）
     * @param techStack
     *        技术栈
     * @param highlights
     *        亮点
     * @param description
     *        描述
     */
    public ProjectExperienceDomainAggregate(ProjectExperienceIdDomainValueObj id, String ownerId, String name,
            String organization, String role, String startDate, String endDate, String techStack, String highlights,
            String description) {
        this.id = requireNotNull(id, "项目经历标识不能为空");
        this.ownerId = requireText(ownerId, "项目经历归属用户不能为空");
        this.name = requireText(name, "项目名称不能为空");
        this.organization = organization;
        this.role = role;
        this.startDate = startDate;
        this.endDate = endDate;
        this.techStack = techStack;
        this.highlights = highlights;
        this.description = description;
    }

    /** 获取项目经历标识。 */
    public ProjectExperienceIdDomainValueObj getId() {
        return id;
    }

    /** 获取归属用户标识。 */
    public String getOwnerId() {
        return ownerId;
    }

    /** 获取项目名称。 */
    public String getName() {
        return name;
    }

    /** 设置项目名称。 */
    public void setName(String name) {
        this.name = requireText(name, "项目名称不能为空");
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

    /** 获取开始时间。 */
    public String getStartDate() {
        return startDate;
    }

    /** 设置开始时间。 */
    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    /** 获取结束时间。 */
    public String getEndDate() {
        return endDate;
    }

    /** 设置结束时间。 */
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

    /** 获取亮点。 */
    public String getHighlights() {
        return highlights;
    }

    /** 设置亮点。 */
    public void setHighlights(String highlights) {
        this.highlights = highlights;
    }

    /** 获取描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * 更新项目经历基本信息。
     *
     * @param name
     *        项目名称
     * @param organization
     *        所属组织
     * @param role
     *        担任角色
     * @param startDate
     *        开始时间（yyyy-MM）
     * @param endDate
     *        结束时间（yyyy-MM，为空表示至今）
     * @param techStack
     *        技术栈
     * @param highlights
     *        亮点
     * @param description
     *        描述
     */
    public void updateInfo(String name, String organization, String role, String startDate, String endDate,
            String techStack, String highlights, String description) {
        this.name = requireText(name, "项目名称不能为空");
        this.organization = organization;
        this.role = role;
        this.startDate = startDate;
        this.endDate = endDate;
        this.techStack = techStack;
        this.highlights = highlights;
        this.description = description;
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    private static <T> T requireNotNull(T value, String message) {
        if (value == null) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

}
