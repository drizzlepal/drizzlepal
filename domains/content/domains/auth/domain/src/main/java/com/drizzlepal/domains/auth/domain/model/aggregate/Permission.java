package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

import java.util.Set;

public class Permission extends AbstractAuditableAggregate {

    private PermissionId id;

    private String name;

    private Set<ResourceId> resourceIds;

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
    public Permission(PermissionId id, String name, Set<ResourceId> resourceIds) {
        this.id = id;
        this.name = name;
        this.resourceIds = resourceIds;
    }

    public PermissionId getId() {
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

    public Set<ResourceId> getResourceIds() {
        return resourceIds;
    }

}
