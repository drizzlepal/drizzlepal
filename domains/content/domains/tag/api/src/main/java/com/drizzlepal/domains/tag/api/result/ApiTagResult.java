package com.drizzlepal.domains.tag.api.result;

import java.util.List;

import com.drizzlepal.domains.common.api.result.AbstractApiResult;

/** 标签结果。 */
public class ApiTagResult extends AbstractApiResult {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final String name;
    private final String slug;
    private final List<String> categoryIds;
    private final String color;
    private final String description;

    /**
     * 构造标签结果。
     *
     * @param id
     *        标识
     * @param name
     *        名称
     * @param slug
     *        URL 友好标识
     * @param categoryIds
     *        所属类别标识列表
     * @param color
     *        颜色
     * @param description
     *        描述
     */
    public ApiTagResult(String id, String name, String slug, List<String> categoryIds, String color,
            String description) {
        this.id = id;
        this.name = name;
        this.slug = slug;
        this.categoryIds = categoryIds == null ? List.of() : List.copyOf(categoryIds);
        this.color = color;
        this.description = description;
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

}
