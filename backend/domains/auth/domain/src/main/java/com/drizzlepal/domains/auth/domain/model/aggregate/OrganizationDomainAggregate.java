package com.drizzlepal.domains.auth.domain.model.aggregate;

import java.util.ArrayList;
import java.util.List;

import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatusDomainEnum;
import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

public class OrganizationDomainAggregate extends AbstractAuditableAggregate {

    /** 组织 ID。 */
    private OrganizationIdDomainValueObj id;

    /** 组织名称。 */
    private String name;

    /** 父组织 ID（顶层组织可为空）。 */
    private OrganizationIdDomainValueObj parentId;

    /** 排序值。 */
    private Integer sort;

    /** 组织状态。 */
    private OrganizationStatusDomainEnum status;

    /** 描述。 */
    private String description;

    /** 标签 ID 列表。 */
    private List<String> tagIds;

    /**
     * 构造组织聚合根。
     *
     * @param id
     *        组织ID
     * @param name
     *        组织名称
     * @param parentId
     *        父组织ID（顶层组织可为空）
     * @param sort
     *        排序值
     * @param status
     *        组织状态
     * @param description
     *        描述
     */
    public OrganizationDomainAggregate(OrganizationIdDomainValueObj id, String name,
            OrganizationIdDomainValueObj parentId, Integer sort, OrganizationStatusDomainEnum status,
            String description) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.status = status;
        this.description = description;
        this.tagIds = new ArrayList<>();
    }

    public OrganizationIdDomainValueObj getId() {
        return id;
    }

    public void setId(OrganizationIdDomainValueObj id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public OrganizationIdDomainValueObj getParentId() {
        return parentId;
    }

    public void setParentId(OrganizationIdDomainValueObj parentId) {
        this.parentId = parentId;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }

    public OrganizationStatusDomainEnum getStatus() {
        return status;
    }

    /**
     * 启用组织：停用 → 启用；已启用时幂等。
     */
    public void activate() {
        requireStatusIn(OrganizationStatusDomainEnum.INACTIVE, "启用");
        this.status = OrganizationStatusDomainEnum.ACTIVE;
    }

    /**
     * 停用组织：启用 → 停用；已停用时幂等。
     */
    public void deactivate() {
        requireStatusIn(OrganizationStatusDomainEnum.ACTIVE, "停用");
        this.status = OrganizationStatusDomainEnum.INACTIVE;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getTagIds() {
        return tagIds;
    }

    public void setTagIds(List<String> tagIds) {
        this.tagIds = tagIds;
    }

    private void requireStatusIn(OrganizationStatusDomainEnum allowedFrom, String action) {
        if (this.status != allowedFrom) {
            throw new IllegalStateTransitionException(
                    String.format("非法状态迁移：组织 %s 当前状态 %s 不允许执行 %s 操作", id.getValue(), this.status, action));
        }
    }

}
