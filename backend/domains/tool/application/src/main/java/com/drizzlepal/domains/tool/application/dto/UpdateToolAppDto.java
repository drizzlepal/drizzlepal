package com.drizzlepal.domains.tool.application.dto;

import java.util.List;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 更新工具命令。 */
public final class UpdateToolAppDto implements ApplicationDto {

    private final String id;

    private final String name;

    private final String description;

    private final String category;

    private final String icon;

    private final Boolean enabled;

    private final Integer sortOrder;

    private final List<String> tagIds;

    /**
     * 构造更新工具命令。
     *
     * @param id
     *        工具标识
     * @param name
     *        工具名
     * @param description
     *        描述
     * @param category
     *        类别
     * @param icon
     *        图标引用
     * @param enabled
     *        是否启用
     * @param sortOrder
     *        排序值
     * @param tagIds
     *        标签标识列表
     */
    public UpdateToolAppDto(String id, String name, String description, String category, String icon, Boolean enabled,
            Integer sortOrder, List<String> tagIds) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.icon = icon;
        this.enabled = enabled;
        this.sortOrder = sortOrder;
        this.tagIds = tagIds;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public String getIcon() {
        return icon;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public List<String> getTagIds() {
        return tagIds;
    }

}
