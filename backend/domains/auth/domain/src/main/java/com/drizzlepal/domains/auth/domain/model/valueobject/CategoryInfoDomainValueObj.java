package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;
import java.util.List;

/** 标签类别信息（数据来自标签领域）。 */
public final class CategoryInfoDomainValueObj extends AbstractDomainValueObject implements DomainValueObject {

    /** 标签类别 ID。 */
    private final String id;

    /** 标签类别名称。 */
    private final String name;

    /** 父类别 ID（顶层类别可为空）。 */
    private final String parentId;

    /** 子类别列表。 */
    private final List<CategoryInfoDomainValueObj> children;

    /**
     * 构造标签类别信息值对象。
     *
     * @param id
     *        类别ID
     * @param name
     *        类别名称
     * @param parentId
     *        父类别ID（顶层类别可为空）
     * @param children
     *        子类别列表
     */
    public CategoryInfoDomainValueObj(String id, String name, String parentId,
            List<CategoryInfoDomainValueObj> children) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.children = children;
    }

    /** 获取标签类别 ID。 */
    public String getId() {
        return id;
    }

    /** 获取标签类别名称。 */
    public String getName() {
        return name;
    }

    /** 获取父类别 ID。 */
    public String getParentId() {
        return parentId;
    }

    /** 获取子类别列表。 */
    public List<CategoryInfoDomainValueObj> getChildren() {
        return children;
    }

}
