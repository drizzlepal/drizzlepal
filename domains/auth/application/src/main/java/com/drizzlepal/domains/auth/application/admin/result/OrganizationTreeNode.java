package com.drizzlepal.domains.auth.application.admin.result;

import java.util.List;

import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatus;

public class OrganizationTreeNode {

    private final String id;

    private final String name;

    private final String parentId;

    private final Integer sort;

    private final OrganizationStatus status;

    private final String description;

    private final List<OrganizationTreeNode> children;

    public OrganizationTreeNode(String id, String name, String parentId, Integer sort, OrganizationStatus status,
            String description, List<OrganizationTreeNode> children) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.status = status;
        this.description = description;
        this.children = children;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getParentId() {
        return parentId;
    }

    public Integer getSort() {
        return sort;
    }

    public OrganizationStatus getStatus() {
        return status;
    }

    public String getDescription() {
        return description;
    }

    public List<OrganizationTreeNode> getChildren() {
        return children;
    }

}
