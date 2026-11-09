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

    /** 构造ToolTagTreeInfraResult。 */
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

    /** 获取标签类别标识。 */
    public String getId() {
        return id;
    }

    /** 设置标签类别标识。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取标签类别名称。 */
    public String getName() {
        return name;
    }

    /** 设置标签类别名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取父类别标识。 */
    public String getParentId() {
        return parentId;
    }

    /** 设置父类别标识。 */
    public void setParentId(String parentId) {
        this.parentId = parentId;
    }

    /** 获取排序序号。 */
    public int getSort() {
        return sort;
    }

    /** 设置排序序号。 */
    public void setSort(int sort) {
        this.sort = sort;
    }

    /** 获取类别描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置类别描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

    /** 获取子类别列表。 */
    public List<ToolTagTreeInfraResult> getChildren() {
        return children;
    }

    /** 设置子类别列表。 */
    public void setChildren(List<ToolTagTreeInfraResult> children) {
        this.children = children;
    }

    /** 获取属下标签列表。 */
    public List<ToolTagInfraResult> getTags() {
        return tags;
    }

    /** 设置属下标签列表。 */
    public void setTags(List<ToolTagInfraResult> tags) {
        this.tags = tags;
    }

}
