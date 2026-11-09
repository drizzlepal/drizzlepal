package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "组织树节点")
public class OrganizationTreeNodeInfraResult implements InfrastructureResponse {

    /** 组织编码。 */
    @Schema(description = "组织编码")
    private String id;

    /** 组织名称。 */
    @Schema(description = "组织名称")
    private String name;

    /** 父组织编码。 */
    @Schema(description = "父组织编码")
    private String parentId;

    /** 排序号。 */
    @Schema(description = "排序号")
    private Integer sort;

    /** 状态。 */
    @Schema(description = "状态")
    private String status;

    /** 描述。 */
    @Schema(description = "描述")
    private String description;

    /** 标签ID列表。 */
    @Schema(description = "标签ID列表")
    private List<String> tagIds;

    /** 创建人。 */
    @Schema(description = "创建人")
    private String createdBy;

    /** 更新人。 */
    @Schema(description = "更新人")
    private String updatedBy;

    /** 创建时间。 */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /** 更新时间。 */
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    /** 子节点。 */
    @Schema(description = "子节点")
    private List<OrganizationTreeNodeInfraResult> children;

    /** 构造OrganizationTreeNodeInfraResult。 */
    public OrganizationTreeNodeInfraResult() {}

    /**
     * 构造 组织树节点响应。
     *
     * @param id
     *        组织编码
     * @param name
     *        组织名称
     * @param parentId
     *        父组织编码
     * @param sort
     *        排序号
     * @param status
     *        状态
     * @param description
     *        描述
     * @param tagIds
     *        标签ID列表
     * @param createdBy
     *        创建人
     * @param updatedBy
     *        更新人
     * @param createdAt
     *        创建时间
     * @param updatedAt
     *        更新时间
     * @param children
     *        子节点
     */
    public OrganizationTreeNodeInfraResult(String id, String name, String parentId, Integer sort, String status,
            String description, List<String> tagIds, String createdBy, String updatedBy, LocalDateTime createdAt,
            LocalDateTime updatedAt, List<OrganizationTreeNodeInfraResult> children) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.status = status;
        this.description = description;
        this.tagIds = tagIds;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.children = children;
    }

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

    /** 获取状态。 */
    public String getStatus() {
        return status;
    }

    /** 设置状态。 */
    public void setStatus(String status) {
        this.status = status;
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

    /** 获取创建人。 */
    public String getCreatedBy() {
        return createdBy;
    }

    /** 设置创建人。 */
    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    /** 获取更新人。 */
    public String getUpdatedBy() {
        return updatedBy;
    }

    /** 设置更新人。 */
    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 设置创建时间。 */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /** 获取更新时间。 */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /** 设置更新时间。 */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    /** 获取子节点。 */
    public List<OrganizationTreeNodeInfraResult> getChildren() {
        return children;
    }

    /** 设置子节点。 */
    public void setChildren(List<OrganizationTreeNodeInfraResult> children) {
        this.children = children;
    }

}
