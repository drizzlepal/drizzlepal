package com.drizzlepal.domains.tool.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.util.List;

public class ToolTagTreeInfraResult implements InfrastructureResponse {

    /** 标签类别标识。 */
    private String id;

    /** 标签类别名称。 */
    private String name;

    /** 父类别标识。 */
    private String parentId;

    /** 排序序号。 */
    private int sort;

    /** 类别描述。 */
    private String description;

    /** 子类别列表。 */
    private List<ToolTagTreeInfraResult> children;

    /** 属下标签列表。 */
    private List<ToolTagInfraResult> tags;

    public ToolTagTreeInfraResult() {}

    /** 全参构造。 */
    public ToolTagTreeInfraResult(String id, String name, String parentId, int sort, String description,
            List<ToolTagTreeInfraResult> children, List<ToolTagInfraResult> tags) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
        this.children = children;
        this.tags = tags;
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

    public int getSort() {
        return sort;
    }

    public void setSort(int sort) {
        this.sort = sort;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<ToolTagTreeInfraResult> getChildren() {
        return children;
    }

    public void setChildren(List<ToolTagTreeInfraResult> children) {
        this.children = children;
    }

    public List<ToolTagInfraResult> getTags() {
        return tags;
    }

    public void setTags(List<ToolTagInfraResult> tags) {
        this.tags = tags;
    }

}
