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

    /** 获取组织编码。 */
    public String getId() {
        return id;
    }

    /** 设置组织编码。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取组织名称。 */
    public String getName() {
        return name;
    }

    /** 设置组织名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取父组织编码。 */
    public String getParentId() {
        return parentId;
    }

    /** 设置父组织编码。 */
    public void setParentId(String parentId) {
        this.parentId = parentId;
    }

    /** 获取排序号。 */
    public Integer getSort() {
        return sort;
    }

    /** 设置排序号。 */
    public void setSort(Integer sort) {
        this.sort = sort;
    }

    /** 获取描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

    /** 获取标签ID列表。 */
    public List<String> getTagIds() {
        return tagIds;
    }

    /** 设置标签ID列表。 */
    public void setTagIds(List<String> tagIds) {
        this.tagIds = tagIds;
    }

}
