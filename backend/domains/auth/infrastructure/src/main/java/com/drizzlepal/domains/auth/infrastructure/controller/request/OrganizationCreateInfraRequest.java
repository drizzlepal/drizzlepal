package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "创建组织请求")
public class OrganizationCreateInfraRequest implements InfrastructureRequest {

    /** 组织编码。 */
    @NotBlank(message = "组织编码不能为空")
    @Schema(description = "组织编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String id;

    /** 组织名称。 */
    @NotBlank(message = "组织名称不能为空")
    @Schema(description = "组织名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    /** 父组织编码。 */
    @Schema(description = "父组织编码")
    private String parentId;

    /** 排序号。 */
    @Schema(description = "排序号")
    private Integer sort;

    /** 描述。 */
    @Schema(description = "描述")
    private String description;

    /** 标签ID列表。 */
    @Schema(description = "标签ID列表")
    private List<String> tagIds;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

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

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getTagIds() {
        return tagIds;
    }

    public void setTagIds(List<String> tagIds) {
        this.tagIds = tagIds;
    }

}
