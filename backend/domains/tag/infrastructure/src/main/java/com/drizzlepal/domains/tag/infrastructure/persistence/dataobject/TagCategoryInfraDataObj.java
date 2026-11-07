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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getParentId() {
        return parentId;
    }

    public void setParentId(String parentId) {
        this.parentId = parentId;
    }

    public int getSort() {
        return sort;
    }

    public void setSort(int sort) {
        this.sort = sort;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Boolean getBuiltIn() {
        return builtIn;
    }

    public void setBuiltIn(Boolean builtIn) {
        this.builtIn = builtIn;
    }

}
