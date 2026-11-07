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

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public boolean isBuiltIn() {
        return builtIn;
    }

    public void setBuiltIn(boolean builtIn) {
        this.builtIn = builtIn;
    }

    public List<ToolTagInfraResult> getTags() {
        return tags;
    }

    public void setTags(List<ToolTagInfraResult> tags) {
        this.tags = tags;
    }

}
