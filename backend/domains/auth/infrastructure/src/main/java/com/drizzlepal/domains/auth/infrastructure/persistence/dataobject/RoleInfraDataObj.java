package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

@TableName("roles")
public class RoleInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /** 角色名称。 */
    private String name;

    /** 角色状态。 */
    private String status;

    /** 是否内置。 */
    private Boolean builtIn;

    /** 获取角色名称。 */
    public String getName() {
        return name;
    }

    /** 设置角色名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取角色状态。 */
    public String getStatus() {
        return status;
    }

    /** 设置角色状态。 */
    public void setStatus(String status) {
        this.status = status;
    }

    /** 获取是否内置。 */
    public Boolean getBuiltIn() {
        return builtIn;
    }

    /** 设置是否内置。 */
    public void setBuiltIn(Boolean builtIn) {
        this.builtIn = builtIn;
    }

}
