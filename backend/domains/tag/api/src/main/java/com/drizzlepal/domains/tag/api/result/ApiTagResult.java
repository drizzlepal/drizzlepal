package com.drizzlepal.domains.tag.api.result;

import com.drizzlepal.domains.common.api.result.AbstractApiResult;

/** 标签结果。 */
public class ApiTagResult extends AbstractApiResult {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final String name;
    private final String categoryId;
    private final String color;
    private final String description;

    /**
     * 构造标签结果。
     *
     * @param id
     *        标识
     * @param name
     *        名称
     * @param categoryId
     *        所属类别标识
     * @param color
     *        颜色
     * @param description
     *        描述
     */
    public ApiTagResult(String id, String name, String categoryId, String color, String description) {
        this.id = id;
        this.name = name;
        this.categoryId = categoryId;
        this.color = color;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public String getColor() {
        return color;
    }

    public String getDescription() {
        return description;
    }

}
