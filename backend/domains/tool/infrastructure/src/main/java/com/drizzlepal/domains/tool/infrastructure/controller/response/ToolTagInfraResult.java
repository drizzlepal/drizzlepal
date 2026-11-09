package com.drizzlepal.domains.tool.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.util.List;

public class ToolTagInfraResult implements InfrastructureResponse {

    /** 标签标识。 */
    private String id;

    /** 标签名称。 */
    private String name;

    /** 关联类别 ID 列表。 */
    private List<String> categoryIds;

    /** 标签颜色。 */
    private String color;

    /** 标签描述。 */
    private String description;

    /** 构造ToolTagInfraResult。 */
    public ToolTagInfraResult() {}

    /** 全参构造。 */
    public ToolTagInfraResult(String id, String name, List<String> categoryIds, String color, String description) {
        this.id = id;
        this.name = name;
        this.categoryIds = categoryIds;
        this.color = color;
        this.description = description;
    }

    /** 获取标签标识。 */
    public String getId() {
        return id;
    }

    /** 设置标签标识。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取标签名称。 */
    public String getName() {
        return name;
    }

    /** 设置标签名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取关联类别 ID 列表。 */
    public List<String> getCategoryIds() {
        return categoryIds;
    }

    /** 设置关联类别 ID 列表。 */
    public void setCategoryIds(List<String> categoryIds) {
        this.categoryIds = categoryIds;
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

}
