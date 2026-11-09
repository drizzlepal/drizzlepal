package com.drizzlepal.domains.tool.application.dto;

import java.util.List;

import com.drizzlepal.domains.tool.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 工具结果（供控制器/API 装配跨域标签）。 */
public class ToolAppDto implements ApplicationDto {

    /**
     * 工具标识
     */
    private final String id;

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
    private final boolean enabled;

    /**
     * 排序值
     */
    private final int sortOrder;

    /**
     * 是否系统内置
     */
    private final boolean builtIn;

    /**
     * 标签列表
     */
    private final List<TagInfoDomainValueObj> tags;

    /**
     * 构造工具结果。
     *
     * @param id
     *        工具标识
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
     * @param builtIn
     *        是否系统内置
     * @param tags
     *        标签列表
     */
    public ToolAppDto(String id, String code, String name, String description, String category, String icon,
            boolean enabled, int sortOrder, boolean builtIn, List<TagInfoDomainValueObj> tags) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.description = description;
        this.category = category;
        this.icon = icon;
        this.enabled = enabled;
        this.sortOrder = sortOrder;
        this.builtIn = builtIn;
        this.tags = tags == null ? List.of() : List.copyOf(tags);
    }

    /** 获取工具标识。 */
    public String getId() {
        return id;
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
    public boolean isEnabled() {
        return enabled;
    }

    /** 获取排序值。 */
    public int getSortOrder() {
        return sortOrder;
    }

    /** 是否系统内置。 */
    public boolean isBuiltIn() {
        return builtIn;
    }

    /** 获取标签列表。 */
    public List<TagInfoDomainValueObj> getTags() {
        return tags;
    }

}
