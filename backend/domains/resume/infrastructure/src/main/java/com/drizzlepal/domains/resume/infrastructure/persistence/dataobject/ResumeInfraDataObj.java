package com.drizzlepal.domains.resume.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 简历主档数据对象。 */
@TableName("resume")
public class ResumeInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /**
     * 拥有者用户 ID。
     */
    private String ownerId;

    /**
     * 简历名称。
     */
    private String name;

    /**
     * 目标岗位。
     */
    private String targetPosition;

    /**
     * 简历状态。
     */
    private String status;

    /**
     * 模板 ID。
     */
    private String templateId;

    /**
     * 个人档案 JSON 字符串。
     */
    private String profileJson;

    /** 获取拥有者用户 ID。 */
    public String getOwnerId() {
        return ownerId;
    }

    /** 设置拥有者用户 ID。 */
    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    /** 获取简历名称。 */
    public String getName() {
        return name;
    }

    /** 设置简历名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取目标岗位。 */
    public String getTargetPosition() {
        return targetPosition;
    }

    /** 设置目标岗位。 */
    public void setTargetPosition(String targetPosition) {
        this.targetPosition = targetPosition;
    }

    /** 获取简历状态。 */
    public String getStatus() {
        return status;
    }

    /** 设置简历状态。 */
    public void setStatus(String status) {
        this.status = status;
    }

    /** 获取模板 ID。 */
    public String getTemplateId() {
        return templateId;
    }

    /** 设置模板 ID。 */
    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    /** 获取个人档案 JSON 字符串。 */
    public String getProfileJson() {
        return profileJson;
    }

    /** 设置个人档案 JSON 字符串。 */
    public void setProfileJson(String profileJson) {
        this.profileJson = profileJson;
    }

}
