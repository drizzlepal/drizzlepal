package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

@TableName("organizations")
public class OrganizationInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /** 组织名称。 */
    private String name;

    /** 父组织 ID。 */
    private String parentId;

    /** 排序号。 */
    private Integer sort;

    /** 组织状态。 */
    private String status;

    /** 组织描述。 */
    private String description;

    /** 获取组织名称。 */
    public String getName() {
        return name;
    }

    /** 设置组织名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取父组织 ID。 */
    public String getParentId() {
        return parentId;
    }

    /** 设置父组织 ID。 */
    public void setParentId(String parentId) {
        this.parentId = parentId;
    }

    /** 获取排序号。 */
    public Integer getSort() {
        return sort;
    }

    /** 设置排序号。 */
    public void setSort(Integer sort) {
        this.sort = sort;
    }

    /** 获取组织状态。 */
    public String getStatus() {
        return status;
    }

    /** 设置组织状态。 */
    public void setStatus(String status) {
        this.status = status;
    }

    /** 获取组织描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置组织描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

}
