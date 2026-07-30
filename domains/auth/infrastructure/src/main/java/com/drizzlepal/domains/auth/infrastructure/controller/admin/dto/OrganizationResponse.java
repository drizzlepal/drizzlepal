package com.drizzlepal.domains.auth.infrastructure.controller.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "组织响应")
public class OrganizationResponse {

    @Schema(description = "组织编码")
    private String id;

    @Schema(description = "组织名称")
    private String name;

    @Schema(description = "父组织编码")
    private String parentId;

    @Schema(description = "排序号")
    private Integer sort;

    @Schema(description = "状态")
    private String status;

    @Schema(description = "描述")
    private String description;

    public OrganizationResponse() {}

    public OrganizationResponse(String id, String name, String parentId, Integer sort, String status,
            String description) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.status = status;
        this.description = description;
    }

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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

}
