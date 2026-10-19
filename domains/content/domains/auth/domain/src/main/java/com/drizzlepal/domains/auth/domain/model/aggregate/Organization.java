package com.drizzlepal.domains.auth.domain.model.aggregate;

import java.util.ArrayList;
import java.util.List;

import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationId;
import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatus;
import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

public class Organization extends AbstractAuditableAggregate {

    private OrganizationId id;

    private String name;

    private OrganizationId parentId;

    private Integer sort;

    private OrganizationStatus status;

    private String description;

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
    public Organization(OrganizationId id, String name, OrganizationId parentId, Integer sort,
            OrganizationStatus status, String description) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.status = status;
        this.description = description;
        this.tagIds = new ArrayList<>();
    }

    public OrganizationId getId() {
        return id;
    }

    public void setId(OrganizationId id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public OrganizationId getParentId() {
        return parentId;
    }

    public void setParentId(OrganizationId parentId) {
        this.parentId = parentId;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }

    public OrganizationStatus getStatus() {
        return status;
    }

    /**
     * 启用组织：停用 → 启用；已启用时幂等。
     */
    public void activate() {
        requireStatusIn(OrganizationStatus.INACTIVE, "启用");
        this.status = OrganizationStatus.ACTIVE;
    }

    /**
     * 停用组织：启用 → 停用；已停用时幂等。
     */
    public void deactivate() {
        requireStatusIn(OrganizationStatus.ACTIVE, "停用");
        this.status = OrganizationStatus.INACTIVE;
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

    private void requireStatusIn(OrganizationStatus allowedFrom, String action) {
        if (this.status != allowedFrom) {
            throw new IllegalStateTransitionException(
                    String.format("非法状态迁移：组织 %s 当前状态 %s 不允许执行 %s 操作", id.getValue(), this.status, action));
        }
    }

}
