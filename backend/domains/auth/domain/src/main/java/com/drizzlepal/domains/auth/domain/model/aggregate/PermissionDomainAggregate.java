package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedExceptionDomainException;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

import java.util.LinkedHashSet;
import java.util.Set;

public class PermissionDomainAggregate extends AbstractAuditableAggregate {

    /** 权限 ID。 */
    private PermissionIdDomainValueObj id;

    /** 权限名称。 */
    private String name;

    /** 关联资源 ID 集合。 */
    private Set<ResourceIdDomainValueObj> resourceIds;

    /**
     * 系统内置标记：内置实体禁止删除且主键不可变
     */
    private boolean builtIn;

    /**
     * 构造权限聚合根。
     *
     * @param id
     *        权限ID
     * @param name
     *        权限名称
     * @param resourceIds
     *        关联资源ID集合
     */
    public PermissionDomainAggregate(PermissionIdDomainValueObj id, String name,
            Set<ResourceIdDomainValueObj> resourceIds) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("权限名称不能为空");
        }
        this.id = id;
        this.name = name;
        this.resourceIds = resourceIds == null ? new LinkedHashSet<>() : new LinkedHashSet<>(resourceIds);
    }

    /** 获取权限 ID。 */
    public PermissionIdDomainValueObj getId() {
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

    /** 获取权限名称。 */
    public String getName() {
        return name;
    }

    /** 获取关联资源 ID 集合。 */
    public Set<ResourceIdDomainValueObj> getResourceIds() {
        return resourceIds;
    }

    /**
     * 重命名权限（名称唯一性由应用层/仓储保证）。
     *
     * @param newName
     *        新权限名称
     */
    public void rename(String newName) {
        if (newName == null || newName.isBlank()) {
            throw new IllegalArgumentException("权限名称不能为空");
        }
        this.name = newName;
    }

    /**
     * 整体替换关联资源 ID 集合。
     *
     * @param newResourceIds
     *        新资源 ID 集合，可为 null
     */
    public void replaceResources(Set<ResourceIdDomainValueObj> newResourceIds) {
        this.resourceIds = newResourceIds == null ? new LinkedHashSet<>() : new LinkedHashSet<>(newResourceIds);
    }

    /**
     * 断言当前权限可被删除：内置权限需授权 {@code button.admin.builtin.delete} 方可删除。
     *
     * @param builtinDeleteGranted
     *        是否具备内置删除授权
     * @throws BuiltInEntityProtectedExceptionDomainException
     *         内置且未授权删除时抛出
     */
    public void assertDeletable(boolean builtinDeleteGranted) {
        if (builtIn && !builtinDeleteGranted) {
            throw new BuiltInEntityProtectedExceptionDomainException("权限", id.getValue());
        }
    }

}
