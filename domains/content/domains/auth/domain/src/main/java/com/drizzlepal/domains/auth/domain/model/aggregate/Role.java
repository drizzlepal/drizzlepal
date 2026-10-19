package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.enums.RoleStatus;
import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

import java.util.Set;

public class Role extends AbstractAuditableAggregate {

    private RoleId id;

    private String name;

    private RoleStatus status;

    private Set<PermissionId> permissionIds;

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
    public Role(RoleId id, String name, RoleStatus status, Set<PermissionId> permissionIds) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.permissionIds = permissionIds;
    }

    public RoleId getId() {
        return id;
    }

    public boolean isBuiltIn() {
        return builtIn;
    }

    public void setBuiltIn(boolean builtIn) {
        this.builtIn = builtIn;
    }

    public String getName() {
        return name;
    }

    public RoleStatus getStatus() {
        return status;
    }

    /**
     * 启用角色：停用 → 启用；已启用时幂等。
     */
    public void activate() {
        requireStatusIn(RoleStatus.INACTIVE, "启用");
        this.status = RoleStatus.ACTIVE;
    }

    /**
     * 停用角色：启用 → 停用；已停用时幂等。
     */
    public void deactivate() {
        requireStatusIn(RoleStatus.ACTIVE, "停用");
        this.status = RoleStatus.INACTIVE;
    }

    public Set<PermissionId> getPermissionIds() {
        return permissionIds;
    }

    private void requireStatusIn(RoleStatus allowedFrom, String action) {
        if (this.status != allowedFrom) {
            throw new IllegalStateTransitionException(
                    String.format("非法状态迁移：角色 %s 当前状态 %s 不允许执行 %s 操作", id.getValue(), this.status, action));
        }
    }

}
