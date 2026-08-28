package com.drizzlepal.domains.auth.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

import java.util.List;

import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatus;

public class CreateOrganizationCommand extends AbstractApplicationCommand {

    private final String id;

    private final String name;

    private final String parentId;

    private final Integer sort;

    private final OrganizationStatus status;

    private final String description;

    private final List<String> tagIds;

    public CreateOrganizationCommand(String id, String name, String parentId, Integer sort, OrganizationStatus status,
            String description, List<String> tagIds) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.status = status;
        this.description = description;
        this.tagIds = tagIds;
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

    public List<String> getTagIds() {
        return tagIds;
    }

}
