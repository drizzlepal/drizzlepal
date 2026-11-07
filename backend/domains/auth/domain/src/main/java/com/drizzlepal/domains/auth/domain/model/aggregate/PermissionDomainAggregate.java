package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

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
        this.id = id;
        this.name = name;
        this.resourceIds = resourceIds;
    }

    public PermissionIdDomainValueObj getId() {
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

    public Set<ResourceIdDomainValueObj> getResourceIds() {
        return resourceIds;
    }

}
