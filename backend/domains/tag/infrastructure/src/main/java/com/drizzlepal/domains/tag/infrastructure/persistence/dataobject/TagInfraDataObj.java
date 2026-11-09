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

    /** 获取标签名称。 */
    public String getName() {
        return name;
    }

    /** 设置标签名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取URL 友好标识（slug）。 */
    public String getSlug() {
        return slug;
    }

    /** 设置URL 友好标识（slug）。 */
    public void setSlug(String slug) {
        this.slug = slug;
    }

    /** 获取标签颜色。 */
    public String getColor() {
        return color;
    }

    /** 设置标签颜色。 */
    public void setColor(String color) {
        this.color = color;
    }

    /** 获取标签描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置标签描述。 */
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

    /** 获取标签使用次数。 */
    public Integer getUsageCount() {
        return usageCount;
    }

    /** 设置标签使用次数。 */
    public void setUsageCount(Integer usageCount) {
        this.usageCount = usageCount;
    }

}
