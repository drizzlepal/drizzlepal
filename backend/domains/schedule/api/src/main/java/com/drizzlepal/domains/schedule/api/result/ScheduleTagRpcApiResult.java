package com.drizzlepal.domains.schedule.api.result;

import java.util.List;

import com.drizzlepal.domains.common.api.result.RpcApiResult;

/** 日程标签结果（数据来自标签领域）。标签可同时属于多个类别。 */
public class ScheduleTagRpcApiResult implements RpcApiResult {

    private static final long serialVersionUID = 1L;

    /**
     * 标识。
     */
    private final String id;

    /**
     * 名称。
     */
    private final String name;

    /**
     * 所属类别标识列表（可同时属于多个类别）。
     */
    private final List<String> categoryIds;

    /**
     * 颜色。
     */
    private final String color;

    /**
     * 构造日程标签结果。
     *
     * @param id
     *        标识
     * @param name
     *        名称
     * @param categoryIds
     *        所属类别标识列表（可同时属于多个类别）
     * @param color
     *        颜色
     */
    public ScheduleTagRpcApiResult(String id, String name, List<String> categoryIds, String color) {
        this.id = id;
        this.name = name;
        this.categoryIds = categoryIds == null ? List.of() : List.copyOf(categoryIds);
        this.color = color;
    }

    /** 获取标签 ID。 */
    public String getId() {
        return id;
    }

    /** 获取标签名称。 */
    public String getName() {
        return name;
    }

    /** 获取类别 ID 列表。 */
    public List<String> getCategoryIds() {
        return categoryIds;
    }

    /** 获取颜色。 */
    public String getColor() {
        return color;
    }

}
