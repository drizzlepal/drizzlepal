package com.drizzlepal.domains.resume.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 项目经历数据对象。 */
@TableName("project_experience")
public class ProjectExperienceInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /**
     * 拥有者用户 ID。
     */
    private String ownerId;

    /**
     * 项目名称。
     */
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

    /** 获取拥有者用户 ID。 */
    public String getOwnerId() {
        return ownerId;
    }

    /** 设置拥有者用户 ID。 */
    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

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
