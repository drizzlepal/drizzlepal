package com.drizzlepal.domains.tag.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;

/** 标签类别聚合。 */
public class TagCategory extends AbstractAuditableAggregate {

    private final TagCategoryId id;

    private String name;

    private TagCategoryId parentId;

    private int sort;

    private String description;

    /**
     * 系统内置标记：内置类别禁止删除且主键不可变
     */
    private boolean builtIn;

    /**
     * 构造标签类别聚合。
     *
     * @param id
     *        类别标识
     * @param name
     *        名称
     * @param parentId
     *        父类别标识
     * @param sort
     *        排序值
     * @param description
     *        描述
     */
    public TagCategory(TagCategoryId id, String name, TagCategoryId parentId, int sort, String description) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
    }

    public TagCategoryId getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public TagCategoryId getParentId() {
        return parentId;
    }

    public void setParentId(TagCategoryId parentId) {
        this.parentId = parentId;
    }

    public int getSort() {
        return sort;
    }

    public void setSort(int sort) {
        this.sort = sort;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isBuiltIn() {
        return builtIn;
    }

    public void setBuiltIn(boolean builtIn) {
        this.builtIn = builtIn;
    }

}
