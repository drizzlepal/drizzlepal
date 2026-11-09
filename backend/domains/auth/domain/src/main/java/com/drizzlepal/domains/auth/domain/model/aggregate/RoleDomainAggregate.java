package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.enums.RoleStatusDomainEnum;
import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

import java.util.Set;

public class RoleDomainAggregate extends AbstractAuditableAggregate {

    /** 角色 ID。 */
    private RoleIdDomainValueObj id;

    /** 角色名称。 */
    private String name;

    /** 角色状态。 */
    private RoleStatusDomainEnum status;

    /** 关联权限 ID 集合。 */
    private Set<PermissionIdDomainValueObj> permissionIds;

    /**
     * 系统内置标记：内置实体禁止删除且主键不可变
     */
    private boolean builtIn;

    /**
     * 构造角色聚合根。
     *
     * @param id
     *        角色ID
     * @param name
     *        角色名称
     * @param status
     *        角色状态
     * @param permissionIds
     *        关联权限ID集合
     */
    public RoleDomainAggregate(RoleIdDomainValueObj id, String name, RoleStatusDomainEnum status,
            Set<PermissionIdDomainValueObj> permissionIds) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.permissionIds = permissionIds;
    }

    /** 获取角色 ID。 */
    public RoleIdDomainValueObj getId() {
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

    /** 获取角色名称。 */
    public String getName() {
        return name;
    }

    /** 获取角色状态。 */
    public RoleStatusDomainEnum getStatus() {
        return status;
    }

    /**
     * 启用角色：停用 → 启用；已启用时幂等。
     */
    public void activate() {
        requireStatusIn(RoleStatusDomainEnum.INACTIVE, "启用");
        this.status = RoleStatusDomainEnum.ACTIVE;
    }

    /**
     * 停用角色：启用 → 停用；已停用时幂等。
     */
    public void deactivate() {
        requireStatusIn(RoleStatusDomainEnum.ACTIVE, "停用");
        this.status = RoleStatusDomainEnum.INACTIVE;
    }

    /** 获取关联权限 ID 集合。 */
    public Set<PermissionIdDomainValueObj> getPermissionIds() {
        return permissionIds;
    }

    private void requireStatusIn(RoleStatusDomainEnum allowedFrom, String action) {
        if (this.status != allowedFrom) {
            throw new IllegalStateTransitionException(
                    String.format("非法状态迁移：角色 %s 当前状态 %s 不允许执行 %s 操作", id.getValue(), this.status, action));
        }
    }

}
