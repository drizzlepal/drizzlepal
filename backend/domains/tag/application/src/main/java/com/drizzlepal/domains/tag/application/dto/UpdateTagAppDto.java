package com.drizzlepal.domains.tag.application.dto;

import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class UpdateTagAppDto implements ApplicationDto {

    /** 标签ID。 */
    private final String id;

    /** 标签名称。 */
    private final String name;

    /** URL 友好标识（可空）。 */
    private final String slug;

    /** 所属类别ID列表（至少一个）。 */
    private final List<String> categoryIds;

    /** 标签颜色。 */
    private final String color;

    /** 描述。 */
    private final String description;

    /** 别名列表（可空，全局唯一）。 */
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
    public UpdateTagAppDto(String id, String name, String slug, List<String> categoryIds, String color,
            String description, List<String> aliases) {
        this.id = id;
        this.name = name;
        this.slug = slug;
        this.categoryIds = categoryIds;
        this.color = color;
        this.description = description;
        this.aliases = aliases;
    }

    /** 获取标签ID。 */
    public String getId() {
        return id;
    }

    /** 获取标签名称。 */
    public String getName() {
        return name;
    }

    /** 获取URL友好标识（可空）。 */
    public String getSlug() {
        return slug;
    }

    /** 获取所属类别ID列表（至少一个）。 */
    public List<String> getCategoryIds() {
        return categoryIds;
    }

    /** 获取标签颜色。 */
    public String getColor() {
        return color;
    }

    /** 获取描述。 */
    public String getDescription() {
        return description;
    }

    /** 获取别名列表（可空，全局唯一）。 */
    public List<String> getAliases() {
        return aliases;
    }

}
