package com.drizzlepal.domains.auth.domain.port;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;
import java.util.List;

/** 标签类别信息（数据来自标签领域）。 */
public final class CategoryInfo extends AbstractDomainValueObject {

    private final String id;

    private final String name;

    private final String parentId;

    private final List<CategoryInfo> children;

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
    public CategoryInfo(String id, String name, String parentId, List<CategoryInfo> children) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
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

    public List<CategoryInfo> getChildren() {
        return children;
    }

}
