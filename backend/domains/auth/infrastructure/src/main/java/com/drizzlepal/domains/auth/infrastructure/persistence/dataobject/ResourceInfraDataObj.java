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

    /** 获取资源类型。 */
    public String getType() {
        return type;
    }

    /** 设置资源类型。 */
    public void setType(String type) {
        this.type = type;
    }

    /** 获取资源名称。 */
    public String getName() {
        return name;
    }

    /** 设置资源名称。 */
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

    /** 获取唯一标签（最多一个）；置空即清除，更新时需显式写回 null。 */
    public String getTagId() {
        return tagId;
    }

    /** 设置唯一标签（最多一个）；置空即清除，更新时需显式写回 null。 */
    public void setTagId(String tagId) {
        this.tagId = tagId;
    }

}
