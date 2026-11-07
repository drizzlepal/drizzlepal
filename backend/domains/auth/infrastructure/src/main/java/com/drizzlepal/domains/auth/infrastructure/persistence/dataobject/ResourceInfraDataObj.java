package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

@TableName("resources")
public class ResourceInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /** 资源类型。 */
    private String type;

    /** 资源名称。 */
    private String name;

    /** 是否内置。 */
    private Boolean builtIn;

    /**
     * 唯一标签（最多一个）；置空即清除，更新时需显式写回 null
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String tagId;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Boolean getBuiltIn() {
        return builtIn;
    }

    public void setBuiltIn(Boolean builtIn) {
        this.builtIn = builtIn;
    }

    public String getTagId() {
        return tagId;
    }

    public void setTagId(String tagId) {
        this.tagId = tagId;
    }

}
