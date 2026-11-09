package com.drizzlepal.domains.tool.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ToolCreateInfraRequest implements InfrastructureRequest {

    /** 工具编码。 */
    @NotBlank(message = "工具编码不能为空")
    @Size(max = 64)
    private String code;

    /** 工具名称。 */
    @NotBlank(message = "工具名称不能为空")
    @Size(max = 128)
    private String name;

    /** 工具描述。 */
    @Size(max = 1024)
    private String description;

    /** 工具分类。 */
    private String category;

    /** 工具图标地址。 */
    @Size(max = 512)
    private String icon;

    /** 是否启用。 */
    private Boolean enabled;

    /** 排序序号。 */
    private Integer sortOrder;

    /** 关联标签 ID 列表。 */
    private List<String> tagIds;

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

    /** 获取是否启用。 */
    public Boolean getEnabled() {
        return enabled;
    }

    /** 设置是否启用。 */
    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    /** 获取排序序号。 */
    public Integer getSortOrder() {
        return sortOrder;
    }

    /** 设置排序序号。 */
    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    /** 获取关联标签 ID 列表。 */
    public List<String> getTagIds() {
        return tagIds;
    }

    /** 设置关联标签 ID 列表。 */
    public void setTagIds(List<String> tagIds) {
        this.tagIds = tagIds;
    }

}
