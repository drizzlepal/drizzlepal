package com.drizzlepal.domains.tag.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

public class UpdateTagCategoryCommand extends AbstractApplicationCommand {

    private final String id;

    private final String name;

    private final String parentId;

    private final int sort;

    private final String description;

    /**
     * 构造更新标签类别命令。
     *
     * @param id
     *        类别ID
     * @param name
     *        类别名称
     * @param parentId
     *        父类别ID
     * @param sort
     *        排序
     * @param description
     *        描述
     */
    public UpdateTagCategoryCommand(String id, String name, String parentId, int sort, String description) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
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

    public int getSort() {
        return sort;
    }

    public String getDescription() {
        return description;
    }

}
