package com.drizzlepal.domains.tag.api.result;

import com.drizzlepal.domains.common.api.result.RpcApiResult;
import java.util.List;

/** 标签类别树节点结果。 */
public class TagCategoryTreeNodeRpcApiResult implements RpcApiResult {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final String name;
    private final String parentId;
    private final int sort;
    private final String description;
    private final List<TagCategoryTreeNodeRpcApiResult> children;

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
     */
    public TagCategoryTreeNodeRpcApiResult(String id, String name, String parentId, int sort, String description,
            List<TagCategoryTreeNodeRpcApiResult> children) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
        this.children = children;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getParentId() {
        return parentId;
    }

    public int getSort() {
        return sort;
    }

    public String getDescription() {
        return description;
    }

    public List<TagCategoryTreeNodeRpcApiResult> getChildren() {
        return children;
    }

}
