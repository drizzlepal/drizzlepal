package com.drizzlepal.domains.tool.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.util.List;

public class ToolInfraResult implements InfrastructureResponse {

    /** 工具标识。 */
    private String id;

    /** 工具编码。 */
    private String code;

    /** 工具名称。 */
    private String name;

    /** 工具描述。 */
    private String description;

    /** 工具分类。 */
    private String category;

    /** 工具图标地址。 */
    private String icon;

    /** 是否启用。 */
    private boolean enabled;

    /** 排序序号。 */
    private int sortOrder;

    /** 是否内置工具。 */
    private boolean builtIn;

    /** 关联标签列表。 */
    private List<ToolTagInfraResult> tags;

    /** 构造ToolInfraResult。 */
    public ToolInfraResult() {}

    /** 全参构造。 */
    public ToolInfraResult(String id, String code, String name, String description, String category, String icon,
            boolean enabled, int sortOrder, boolean builtIn, List<ToolTagInfraResult> tags) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.description = description;
        this.category = category;
        this.icon = icon;
        this.enabled = enabled;
        this.sortOrder = sortOrder;
        this.builtIn = builtIn;
        this.tags = tags;
    }

    /** 获取工具标识。 */
    public String getId() {
        return id;
    }

    /** 设置工具标识。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取工具编码。 */
    public String getCode() {
        return code;
    }

    /** 设置工具编码。 */
    public void setCode(String code) {
        this.code = code;
    }

    /** 获取工具名称。 */
    public String getName() {
        return name;
    }

    /** 设置工具名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取工具描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置工具描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

    /** 获取工具分类。 */
    public String getCategory() {
        return category;
    }

    /** 设置工具分类。 */
    public void setCategory(String category) {
        this.category = category;
    }

    /** 获取工具图标地址。 */
    public String getIcon() {
        return icon;
    }

    /** 设置工具图标地址。 */
    public void setIcon(String icon) {
        this.icon = icon;
    }

    /** 是否是否启用。 */
    public boolean isEnabled() {
        return enabled;
    }

    /** 设置是否启用。 */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /** 获取排序序号。 */
    public int getSortOrder() {
        return sortOrder;
    }

    /** 设置排序序号。 */
    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    /** 是否是否内置工具。 */
    public boolean isBuiltIn() {
        return builtIn;
    }

    /** 设置是否内置工具。 */
    public void setBuiltIn(boolean builtIn) {
        this.builtIn = builtIn;
    }

    /** 获取关联标签列表。 */
    public List<ToolTagInfraResult> getTags() {
        return tags;
    }

    /** 设置关联标签列表。 */
    public void setTags(List<ToolTagInfraResult> tags) {
        this.tags = tags;
    }

}
