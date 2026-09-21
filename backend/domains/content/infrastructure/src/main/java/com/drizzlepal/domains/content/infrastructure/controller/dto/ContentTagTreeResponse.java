package com.drizzlepal.domains.content.infrastructure.controller.dto;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureResponse;

import java.util.List;

/** 内容标签类别树响应。 */
public class ContentTagTreeResponse implements InfrastructureResponse {

    private final String id;

    private final String name;

    private final String parentId;

    private final int sort;

    private final String description;

    private final List<ContentTagTreeResponse> children;

    private final List<ContentTagResponse> tags;

    /**
     * 构造 ContentTagTreeResponse。
     *
     * @param id
     *        类别 ID
     * @param name
     *        类别名称
     * @param parentId
     *        父类别 ID
     * @param sort
     *        排序值
     * @param description
     *        类别描述
     * @param children
     *        子类别列表
     * @param tags
     *        类别下标签列表
     */
    public ContentTagTreeResponse(String id, String name, String parentId, int sort, String description,
            List<ContentTagTreeResponse> children, List<ContentTagResponse> tags) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
        this.children = children;
        this.tags = tags;
    }

    /**
     * 获取类别 ID。
     *
     * @return 类别 ID
     */
    public String getId() {
        return id;
    }

    /**
     * 获取类别名称。
     *
     * @return 类别名称
     */
    public String getName() {
        return name;
    }

    /**
     * 获取父类别 ID。
     *
     * @return 父类别 ID
     */
    public String getParentId() {
        return parentId;
    }

    /**
     * 获取排序值。
     *
     * @return 排序值
     */
    public int getSort() {
        return sort;
    }

    /**
     * 获取类别描述。
     *
     * @return 类别描述
     */
    public String getDescription() {
        return description;
    }

    /**
     * 获取子类别列表。
     *
     * @return 子类别列表
     */
    public List<ContentTagTreeResponse> getChildren() {
        return children;
    }

    /**
     * 获取类别下标签列表。
     *
     * @return 类别下标签列表
     */
    public List<ContentTagResponse> getTags() {
        return tags;
    }

}
