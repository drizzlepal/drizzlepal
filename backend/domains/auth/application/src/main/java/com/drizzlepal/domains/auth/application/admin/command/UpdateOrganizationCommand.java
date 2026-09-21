package com.drizzlepal.domains.auth.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

import java.util.List;

public class UpdateOrganizationCommand extends AbstractApplicationCommand {

    private final String id;

    private final String name;

    private final String parentId;

    private final Integer sort;

    private final String description;

    private final List<String> tagIds;

    /**
     * 构造更新组织命令。
     *
     * @param id
     *        组织ID
     * @param name
     *        组织名称
     * @param parentId
     *        父组织ID
     * @param sort
     *        排序值
     * @param description
     *        描述
     * @param tagIds
     *        标签ID列表
     */
    public UpdateOrganizationCommand(String id, String name, String parentId, Integer sort, String description,
            List<String> tagIds) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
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

    public String getDescription() {
        return description;
    }

    public List<String> getTagIds() {
        return tagIds;
    }

}
