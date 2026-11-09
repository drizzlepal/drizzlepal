package com.drizzlepal.domains.tag.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

@TableName("tag_category")
public class TagCategoryInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /**
     * 标签类别名称。
     */
    private String name;

    /**
     * 父类别ID，根类别为 null。
     */
    private String parentId;

    /**
     * 排序序号。
     */
    private int sort;

    /**
     * 类别描述。
     */
    private String description;

    /**
     * 是否系统内置。
     */
    private Boolean builtIn;

    /** 获取标签类别名称。 */
    public String getName() {
        return name;
    }

    /** 设置标签类别名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取父类别ID，根类别为 null。 */
    public String getParentId() {
        return parentId;
    }

    /** 设置父类别ID，根类别为 null。 */
    public void setParentId(String parentId) {
        this.parentId = parentId;
    }

    /** 获取排序序号。 */
    public int getSort() {
        return sort;
    }

    /** 设置排序序号。 */
    public void setSort(int sort) {
        this.sort = sort;
    }

    /** 获取类别描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置类别描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

    /** 获取是否系统内置。 */
    public Boolean getBuiltIn() {
        return builtIn;
    }

    /** 设置是否系统内置。 */
    public void setBuiltIn(Boolean builtIn) {
        this.builtIn = builtIn;
    }

}
