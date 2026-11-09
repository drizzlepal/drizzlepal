package com.drizzlepal.domains.content.api.result;

import java.util.List;

import com.drizzlepal.domains.common.api.result.RpcApiResult;

/** 内容标签结果（数据来自标签领域）。标签可同时属于多个类别。 */
public class ContentTagRpcApiResult implements RpcApiResult {

    private static final long serialVersionUID = 1L;

    /**
     * 标签标识
     */
    private final String id;
    /**
     * 标签名称
     */
    private final String name;
    /**
     * 所属类别标识列表（可同时属于多个类别）
     */
    private final List<String> categoryIds;
    /**
     * 标签颜色
     */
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
    public ContentTagRpcApiResult(String id, String name, List<String> categoryIds, String color) {
        this.id = id;
        this.name = name;
        this.categoryIds = categoryIds == null ? List.of() : List.copyOf(categoryIds);
        this.color = color;
    }

    /** 获取标签标识。 */
    public String getId() {
        return id;
    }

    /** 获取标签名称。 */
    public String getName() {
        return name;
    }

    /** 获取所属类别标识列表。 */
    public List<String> getCategoryIds() {
        return categoryIds;
    }

    /** 获取标签颜色。 */
    public String getColor() {
        return color;
    }

}
