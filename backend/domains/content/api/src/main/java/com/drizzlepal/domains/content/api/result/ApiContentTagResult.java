package com.drizzlepal.domains.content.api.result;

import java.util.List;

import com.drizzlepal.domains.common.api.result.AbstractApiResult;

/** 内容标签结果（数据来自标签领域）。标签可同时属于多个类别。 */
public class ApiContentTagResult extends AbstractApiResult {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final String name;
    private final List<String> categoryIds;
    private final String color;

    /**
     * 构造内容标签结果。
     *
     * @param id
     *        标签标识
     * @param name
     *        标签名称
     * @param categoryIds
     *        所属类别标识列表（可同时属于多个类别）
     * @param color
     *        标签颜色
     */
    public ApiContentTagResult(String id, String name, List<String> categoryIds, String color) {
        this.id = id;
        this.name = name;
        this.categoryIds = categoryIds == null ? List.of() : List.copyOf(categoryIds);
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<String> getCategoryIds() {
        return categoryIds;
    }

    public String getColor() {
        return color;
    }

}
