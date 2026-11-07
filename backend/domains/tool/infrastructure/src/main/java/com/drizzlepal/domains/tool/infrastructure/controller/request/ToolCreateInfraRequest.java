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

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public List<String> getTagIds() {
        return tagIds;
    }

    public void setTagIds(List<String> tagIds) {
        this.tagIds = tagIds;
    }

}
