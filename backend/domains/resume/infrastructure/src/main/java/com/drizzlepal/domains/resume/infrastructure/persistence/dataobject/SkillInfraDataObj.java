package com.drizzlepal.domains.resume.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 技能数据对象。 */
@TableName("skill")
public class SkillInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /**
     * 拥有者用户 ID。
     */
    private String ownerId;

    /**
     * 技能名称。
     */
    private String name;

    /**
     * 技能类别。
     */
    private String category;

    /**
     * 熟练度（1~5）。
     */
    private Integer proficiency;

    /**
     * 使用年限。
     */
    private Integer years;

    /**
     * 技能描述。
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

    /** 获取技能名称。 */
    public String getName() {
        return name;
    }

    /** 设置技能名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取技能类别。 */
    public String getCategory() {
        return category;
    }

    /** 设置技能类别。 */
    public void setCategory(String category) {
        this.category = category;
    }

    /** 获取熟练度（1~5）。 */
    public Integer getProficiency() {
        return proficiency;
    }

    /** 设置熟练度（1~5）。 */
    public void setProficiency(Integer proficiency) {
        this.proficiency = proficiency;
    }

    /** 获取使用年限。 */
    public Integer getYears() {
        return years;
    }

    /** 设置使用年限。 */
    public void setYears(Integer years) {
        this.years = years;
    }

    /** 获取技能描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置技能描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

}
