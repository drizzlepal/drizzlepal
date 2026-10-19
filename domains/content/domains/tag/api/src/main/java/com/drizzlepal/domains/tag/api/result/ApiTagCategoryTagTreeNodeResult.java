package com.drizzlepal.domains.tag.api.result;

import com.drizzlepal.domains.common.api.result.AbstractApiResult;
import java.util.List;

/** 标签类别树节点结果（含该类别下的标签列表）。 */
public class ApiTagCategoryTagTreeNodeResult extends AbstractApiResult {

    private static final long serialVersionUID = 1L;

    private final String id;

    private final String name;

    private final String parentId;

    private final int sort;

    private final String description;

    private final List<ApiTagCategoryTagTreeNodeResult> children;

    private final List<ApiTagResult> tags;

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
    public ApiTagCategoryTagTreeNodeResult(String id, String name, String parentId, int sort, String description,
            List<ApiTagCategoryTagTreeNodeResult> children, List<ApiTagResult> tags) {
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

    public List<ApiTagCategoryTagTreeNodeResult> getChildren() {
        return children;
    }

    public List<ApiTagResult> getTags() {
        return tags;
    }

}
