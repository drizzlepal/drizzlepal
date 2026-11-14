package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.enums.ResourceTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedExceptionDomainException;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

public class ResourceDomainAggregate extends AbstractAuditableAggregate {

    /** 资源 ID。 */
    private ResourceIdDomainValueObj id;

    /** 资源类型。 */
    private ResourceTypeDomainEnum type;

    /** 资源名称。 */
    private String name;

    /**
     * 系统内置标记：内置实体禁止删除且主键不可变
     */
    private boolean builtIn;

    /**
     * 唯一标签（最多一个，来自 tag 域统一分类树）；为空表示未绑定标签
     */
    private String tagId;

    /**
     * 构造资源聚合根。
     *
     * @param id
     *        资源ID
     * @param type
     *        资源类型
     * @param name
     *        资源名称
     */
    public ResourceDomainAggregate(ResourceIdDomainValueObj id, ResourceTypeDomainEnum type, String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("资源名称不能为空");
        }
        this.id = id;
        this.type = type;
        this.name = name;
    }

    /** 获取资源 ID。 */
    public ResourceIdDomainValueObj getId() {
        return id;
    }

    /** 是否系统内置实体。 */
    public boolean isBuiltIn() {
        return builtIn;
    }

    /** 设置系统内置标记。 */
    public void setBuiltIn(boolean builtIn) {
        this.builtIn = builtIn;
    }

    /** 获取资源类型。 */
    public ResourceTypeDomainEnum getType() {
        return type;
    }

    /** 获取资源名称。 */
    public String getName() {
        return name;
    }

    /** 重命名资源（名称唯一性由应用层/仓储保证）。 */
    public void rename(String newName) {
        if (newName == null || newName.isBlank()) {
            throw new IllegalArgumentException("资源名称不能为空");
        }
        this.name = newName;
    }

    /** 获取绑定的标签 ID。 */
    public String getTagId() {
        return tagId;
    }

    /**
     * 绑定标签（传入 null 表示解绑）。
     *
     * @param tagId
     *        标签 ID，可为空
     */
    public void bindTag(String tagId) {
        this.tagId = tagId;
    }

    /**
     * 断言当前资源可被删除：内置资源需授权 {@code button.admin.builtin.delete} 方可删除。
     *
     * @param builtinDeleteGranted
     *        是否具备内置删除授权
     * @throws BuiltInEntityProtectedExceptionDomainException
     *         内置且未授权删除时抛出
     */
    public void assertDeletable(boolean builtinDeleteGranted) {
        if (builtIn && !builtinDeleteGranted) {
            throw new BuiltInEntityProtectedExceptionDomainException("资源", id.getValue());
        }
    }

}
