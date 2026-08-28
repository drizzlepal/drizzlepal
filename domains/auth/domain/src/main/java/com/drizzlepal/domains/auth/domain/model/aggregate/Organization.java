package com.drizzlepal.domains.auth.domain.model.aggregate;

import java.util.ArrayList;
import java.util.List;

import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationId;
import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatus;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

public class Organization extends AbstractAuditableAggregate {

    private OrganizationId id;

    private String name;

    private OrganizationId parentId;

    private Integer sort;

    private OrganizationStatus status;

    private String description;

    private List<String> tagIds;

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

    public void setStatus(OrganizationStatus status) {
        this.status = status;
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

}
