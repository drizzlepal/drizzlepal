package com.drizzlepal.domains.content.domain.model.valueobject;

import java.util.List;
import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 标签类别树节点（含该类别下的标签列表，数据来自标签领域）。 */
public final class TagCategoryNodeDomainValueObj extends AbstractDomainValueObject {

    /**
     * 类别标识
     */
    private final String id;

    /**
     * 类别名称
     */
    private final String name;

    /**
     * 父类别标识，为 null 表示根节点
     */
    private final String parentId;

    /**
     * 排序序号
     */
    private final int sort;

    /**
     * 类别描述
     */
    private final String description;

    /**
     * 子类别节点列表
     */
    private final List<TagCategoryNodeDomainValueObj> children;

    /**
     * 该类别下的标签列表
     */
    private final List<TagInfoDomainValueObj> tags;

    /**
     * 构造标签类别树节点。
     *
     * @param id
     *        类别标识
     * @param name
     *        类别名称
     * @param parentId
     *        父类别标识，为 null 表示根节点
     * @param sort
     *        排序序号
     * @param description
     *        类别描述
     * @param children
     *        子类别节点列表
     * @param tags
     *        该类别下的标签列表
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

    /** 获取类别标识。 */
    public String getId() {
        return id;
    }

    /** 获取类别名称。 */
    public String getName() {
        return name;
    }

    /** 获取父类别标识，为 null 表示根节点。 */
    public String getParentId() {
        return parentId;
    }

    /** 获取排序序号。 */
    public int getSort() {
        return sort;
    }

    /** 获取类别描述。 */
    public String getDescription() {
        return description;
    }

    /** 获取子类别节点列表。 */
    public List<TagCategoryNodeDomainValueObj> getChildren() {
        return children;
    }

    /** 获取该类别下的标签列表。 */
    public List<TagInfoDomainValueObj> getTags() {
        return tags;
    }

}
