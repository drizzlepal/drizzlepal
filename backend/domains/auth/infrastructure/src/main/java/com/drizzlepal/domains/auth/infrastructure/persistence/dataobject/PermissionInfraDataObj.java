package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

@TableName("permissions")
public class PermissionInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /** 权限名称。 */
    private String name;

    /** 是否内置。 */
    private Boolean builtIn;

    /** 获取权限名称。 */
    public String getName() {
        return name;
    }

    /** 设置权限名称。 */
    public void setName(String name) {
        this.name = name;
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
