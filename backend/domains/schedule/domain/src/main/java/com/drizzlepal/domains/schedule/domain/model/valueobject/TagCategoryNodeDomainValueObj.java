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
    public List<TagCategoryNodeDomainValueObj> getChildren() {
        return children;
    }

    /** 获取标签信息列表。 */
    public List<TagInfoDomainValueObj> getTags() {
        return tags;
    }

}
