package com.drizzlepal.domains.tool.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.util.List;

/** 标签类别树节点（供工具标签树展示）。 */
public final class TagCategoryNodeDomainValueObj implements DomainValueObject {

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
    private final List<TagCategoryNodeDomainValueObj> children;

    /** 标签信息列表。 */
    private final List<TagInfoDomainValueObj> tags;

    /**
     * 构造标签类别节点。
     *
     * @param id
     *        类别标识
     * @param name
     *        类别名
     * @param parentId
     *        父类别标识
     * @param sort
     *        排序值
     * @param description
     *        描述
     * @param children
     *        子类别
     * @param tags
     *        该类别下标签
     */
    public TagCategoryNodeDomainValueObj(String id, String name, String parentId, int sort, String description,
            List<TagCategoryNodeDomainValueObj> children, List<TagInfoDomainValueObj> tags) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
        this.children = children == null ? List.of() : List.copyOf(children);
        this.tags = tags == null ? List.of() : List.copyOf(tags);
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

    public List<TagCategoryNodeDomainValueObj> getChildren() {
        return children;
    }

    public List<TagInfoDomainValueObj> getTags() {
        return tags;
    }

}
