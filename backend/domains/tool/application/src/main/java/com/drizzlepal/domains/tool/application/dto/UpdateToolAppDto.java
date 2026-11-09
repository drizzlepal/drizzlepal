package com.drizzlepal.domains.tool.application.dto;

import java.util.List;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 更新工具命令。 */
public final class UpdateToolAppDto implements ApplicationDto {

    /**
     * 工具标识
     */
    private final String id;

    /**
     * 工具名
     */
    private final String name;

    /**
     * 描述
     */
    private final String description;

    /**
     * 类别
     */
    private final String category;

    /**
     * 图标引用
     */
    private final String icon;

    /**
     * 是否启用
     */
    private final Boolean enabled;

    /**
     * 排序值
     */
    private final Integer sortOrder;

    /**
     * 标签标识列表
     */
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

    /** 获取工具标识。 */
    public String getId() {
        return id;
    }

    /** 获取工具名。 */
    public String getName() {
        return name;
    }

    /** 获取描述。 */
    public String getDescription() {
        return description;
    }

    /** 获取类别。 */
    public String getCategory() {
        return category;
    }

    /** 获取图标引用。 */
    public String getIcon() {
        return icon;
    }

    /** 是否启用。 */
    public Boolean getEnabled() {
        return enabled;
    }

    /** 获取排序值。 */
    public Integer getSortOrder() {
        return sortOrder;
    }

    /** 获取标签标识列表。 */
    public List<String> getTagIds() {
        return tagIds;
    }

}
