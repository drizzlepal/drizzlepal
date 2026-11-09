package com.drizzlepal.domains.tool.application.dto;

import java.util.List;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 创建工具命令。 */
public final class CreateToolAppDto implements ApplicationDto {

    /**
     * 工具编码
     */
    private final String code;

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
     * 构造创建工具命令。
     *
     * @param code
     *        工具编码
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
    public CreateToolAppDto(String code, String name, String description, String category, String icon, Boolean enabled,
            Integer sortOrder, List<String> tagIds) {
        this.code = code;
        this.name = name;
        this.description = description;
        this.category = category;
        this.icon = icon;
        this.enabled = enabled;
        this.sortOrder = sortOrder;
        this.tagIds = tagIds;
    }

    /** 获取工具编码。 */
    public String getCode() {
        return code;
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
