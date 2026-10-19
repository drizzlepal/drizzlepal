package com.drizzlepal.domains.tag.application.admin.command;

import java.util.List;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

public class UpdateTagCommand extends AbstractApplicationCommand {

    private final String id;

    private final String name;

    private final String slug;

    private final List<String> categoryIds;

    private final String color;

    private final String description;

    private final List<String> aliases;

    /**
     * 构造更新标签命令。
     *
     * @param id
     *        标签ID
     * @param name
     *        标签名称
     * @param slug
     *        URL 友好标识（可空）
     * @param categoryIds
     *        所属类别ID列表（至少一个）
     * @param color
     *        标签颜色
     * @param description
     *        描述
     * @param aliases
     *        别名列表（可空，全局唯一）
     */
    public UpdateTagCommand(String id, String name, String slug, List<String> categoryIds, String color,
            String description, List<String> aliases) {
        this.id = id;
        this.name = name;
        this.slug = slug;
        this.categoryIds = categoryIds;
        this.color = color;
        this.description = description;
        this.aliases = aliases;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSlug() {
        return slug;
    }

    public List<String> getCategoryIds() {
        return categoryIds;
    }

    public String getColor() {
        return color;
    }

    public String getDescription() {
        return description;
    }

    public List<String> getAliases() {
        return aliases;
    }

}
