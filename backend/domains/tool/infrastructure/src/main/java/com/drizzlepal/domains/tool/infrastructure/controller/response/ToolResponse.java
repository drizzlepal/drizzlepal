package com.drizzlepal.domains.tool.infrastructure.controller.response;

import java.util.List;

public class ToolResponse {

    private String id;

    private String code;

    private String name;

    private String description;

    private String category;

    private String icon;

    private boolean enabled;

    private int sortOrder;

    private boolean builtIn;

    private List<ToolTagResponse> tags;

    public ToolResponse() {}

    /** 全参构造。 */
    public ToolResponse(String id, String code, String name, String description, String category, String icon,
            boolean enabled, int sortOrder, boolean builtIn, List<ToolTagResponse> tags) {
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

    public List<ToolTagResponse> getTags() {
        return tags;
    }

    public void setTags(List<ToolTagResponse> tags) {
        this.tags = tags;
    }

}
