package com.drizzlepal.domains.resume.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 简历模板数据对象（内置模板 owner_id 为空）。 */
@TableName("resume_template")
public class ResumeTemplateInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /**
     * 拥有者用户 ID。
     */
    private String ownerId;

    /**
     * 模板名称。
     */
    private String name;

    /**
     * 模板描述。
     */
    private String description;

    /**
     * 布局 JSON 字符串。
     */
    private String layoutJson;

    /**
     * 是否内置模板。
     */
    private Boolean builtin;

    /** 获取拥有者用户 ID。 */
    public String getOwnerId() {
        return ownerId;
    }

    /** 设置拥有者用户 ID。 */
    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    /** 获取模板名称。 */
    public String getName() {
        return name;
    }

    /** 设置模板名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取模板描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置模板描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

    /** 获取布局 JSON 字符串。 */
    public String getLayoutJson() {
        return layoutJson;
    }

    /** 设置布局 JSON 字符串。 */
    public void setLayoutJson(String layoutJson) {
        this.layoutJson = layoutJson;
    }

    /** 获取是否内置模板。 */
    public Boolean getBuiltin() {
        return builtin;
    }

    /** 设置是否内置模板。 */
    public void setBuiltin(Boolean builtin) {
        this.builtin = builtin;
    }

}
