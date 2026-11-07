package com.drizzlepal.domains.schedule.domain.model.valueobject;

import java.util.List;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 标签类别树节点（含该类别下的标签列表，数据来自标签领域）。 */
public final class TagCategoryNodeDomainValueObj extends AbstractDomainValueObject {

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
     * 构造标签类别树节点。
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
     *        标签信息列表
     */
    public TagCategoryNodeDomainValueObj(String id, String name, String parentId, int sort, String description,
            List<TagCategoryNodeDomainValueObj> children, List<TagInfoDomainValueObj> tags) {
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

    public List<TagCategoryNodeDomainValueObj> getChildren() {
        return children;
    }

    public List<TagInfoDomainValueObj> getTags() {
        return tags;
    }

}
