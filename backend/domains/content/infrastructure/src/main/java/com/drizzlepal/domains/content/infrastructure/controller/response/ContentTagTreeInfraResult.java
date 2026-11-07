package com.drizzlepal.domains.content.infrastructure.controller.response;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 内容标签类别树响应。 */
public class ContentTagTreeInfraResult implements InfrastructureResponse {

    /** 类别 ID。 */
    private final String id;

    /** 类别名称。 */
    private final String name;

    /** 父类别 ID。 */
    private final String parentId;

    /** 排序值。 */
    private final int sort;

    /** 类别描述。 */
    private final String description;

    /** 子类别列表。 */
    private final List<ContentTagTreeInfraResult> children;

    /** 类别下标签列表。 */
    private final List<ContentTagInfraResult> tags;

    /**
     * 构造 ContentTagTreeInfraResult。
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
    public ContentTagTreeInfraResult(String id, String name, String parentId, int sort, String description,
            List<ContentTagTreeInfraResult> children, List<ContentTagInfraResult> tags) {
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
    public List<ContentTagTreeInfraResult> getChildren() {
        return children;
    }

    /**
     * 获取类别下标签列表。
     *
     * @return 类别下标签列表
     */
    public List<ContentTagInfraResult> getTags() {
        return tags;
    }

}
