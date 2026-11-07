package com.drizzlepal.domains.tag.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

@TableName("tag")
public class TagInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /**
     * 标签名称。
     */
    private String name;

    /**
     * URL 友好标识（slug）。
     */
    private String slug;

    /**
     * 标签颜色。
     */
    private String color;

    /**
     * 标签描述。
     */
    private String description;

    /**
     * 是否系统内置。
     */
    private Boolean builtIn;

    /**
     * 标签使用次数。
     */
    private Integer usageCount;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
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

    public Integer getUsageCount() {
        return usageCount;
    }

    public void setUsageCount(Integer usageCount) {
        this.usageCount = usageCount;
    }

}
