package com.drizzlepal.domains.tag.api.result;

import com.drizzlepal.domains.common.api.result.RpcApiResult;
import java.util.List;

/** 标签类别树节点结果（含该类别下的标签列表）。 */
public class TagCategoryTagTreeNodeRpcApiResult implements RpcApiResult {

    private static final long serialVersionUID = 1L;

    /** 标识。 */
    private final String id;

    /** 名称。 */
    private final String name;

    /** 父节点标识。 */
    private final String parentId;

    /** 排序值。 */
    private final int sort;

    /** 描述。 */
    private final String description;

    /** 子节点列表。 */
    private final List<TagCategoryTagTreeNodeRpcApiResult> children;

    /** 标签列表。 */
    private final List<TagRpcApiResult> tags;

    /**
     * 构造标签类别树节点结果。
     *
     * @param id
     *        标识
     * @param name
     *        名称
     * @param parentId
     *        父节点标识
     * @param sort
     *        排序值
     * @param description
     *        描述
     * @param children
     *        子节点列表
     * @param tags
     *        标签列表
     */
    public TagCategoryTagTreeNodeRpcApiResult(String id, String name, String parentId, int sort, String description,
            List<TagCategoryTagTreeNodeRpcApiResult> children, List<TagRpcApiResult> tags) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
        this.children = children;
        this.tags = tags;
    }

    /** 获取标识。 */
    public String getId() {
        return id;
    }

    /** 获取名称。 */
    public String getName() {
        return name;
    }

    /** 获取父节点标识。 */
    public String getParentId() {
        return parentId;
    }

    /** 获取排序值。 */
    public int getSort() {
        return sort;
    }

    /** 获取描述。 */
    public String getDescription() {
        return description;
    }

    /** 获取子节点列表。 */
    public List<TagCategoryTagTreeNodeRpcApiResult> getChildren() {
        return children;
    }

    /** 获取标签列表。 */
    public List<TagRpcApiResult> getTags() {
        return tags;
    }

}
