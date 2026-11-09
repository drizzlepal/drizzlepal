package com.drizzlepal.domains.tag.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.tag.domain.exception.BuiltInEntityProtectedExceptionDomainException;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;

/**
 * 标签类别聚合。
 *
 * <p>
 * 类别保持树形结构（仅分类成树，标签为叶子）。内置类别禁止删除且主键不可变。
 * </p>
 */
public class TagCategoryDomainAggregate extends AbstractAuditableAggregate {

    /** 类别标识。 */
    private final TagCategoryIdDomainValueObj id;

    /** 名称。 */
    private String name;

    /** 父类别标识。 */
    private TagCategoryIdDomainValueObj parentId;

    /** 排序值。 */
    private int sort;

    /** 描述。 */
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
    public TagCategoryDomainAggregate(TagCategoryIdDomainValueObj id, String name, TagCategoryIdDomainValueObj parentId,
            int sort, String description) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
    }

    /** 获取类别标识。 */
    public TagCategoryIdDomainValueObj getId() {
        return id;
    }

    /** 获取名称。 */
    public String getName() {
        return name;
    }

    /**
     * 重命名类别（名称唯一性由应用层/仓储保证）。
     *
     * @param name
     *        新名称
     */
    public void rename(String name) {
        this.name = name;
    }

    /** 获取父类别标识。 */
    public TagCategoryIdDomainValueObj getParentId() {
        return parentId;
    }

    /**
     * 重新挂载父类别（父子/环校验由领域服务保证）。
     *
     * @param parentId
     *        新父类别标识，可为 {@code null} 表示根节点
     */
    public void reparent(TagCategoryIdDomainValueObj parentId) {
        this.parentId = parentId;
    }

    /** 获取排序值。 */
    public int getSort() {
        return sort;
    }

    /**
     * 调整排序值。
     *
     * @param sort
     *        新排序值
     */
    public void resort(int sort) {
        this.sort = sort;
    }

    /** 获取描述。 */
    public String getDescription() {
        return description;
    }

    /**
     * 修改类别描述。
     *
     * @param description
     *        新描述
     */
    public void changeDescription(String description) {
        this.description = description;
    }

    /** 是否系统内置。 */
    public boolean isBuiltIn() {
        return builtIn;
    }

    /**
     * 标记为系统内置。
     */
    public void markBuiltIn() {
        this.builtIn = true;
    }

    /**
     * 设置内置标记（仅供基础设施装配时从持久化状态恢复）。
     *
     * @param builtIn
     *        是否内置
     */
    public void setBuiltIn(boolean builtIn) {
        this.builtIn = builtIn;
    }

    /**
     * 断言当前类别可被删除：内置类别需授权 {@code button.admin.builtin.delete} 方可删除。
     *
     * @param builtinDeleteGranted
     *        是否具备内置删除授权
     * @throws BuiltInEntityProtectedExceptionDomainException
     *         内置且未授权删除时抛出
     */
    public void assertDeletable(boolean builtinDeleteGranted) {
        if (builtIn && !builtinDeleteGranted) {
            throw new BuiltInEntityProtectedExceptionDomainException("标签类别", id.getValue());
        }
    }

}
