package com.drizzlepal.domains.tag.api.result;

import java.util.List;

import com.drizzlepal.domains.common.api.result.RpcApiResult;

/**
 * 标签详情结果（含别名与使用次数）。供标签详情/按 ID 批量查询等需要治理信息的接口使用； 标签树节点仍使用精简的
 * {@link TagRpcApiResult}，不携带 usage_count。
 */
public class TagDetailRpcApiResult implements RpcApiResult {

    private static final long serialVersionUID = 1L;

    /** 标识。 */
    private final String id;

    /** 名称。 */
    private final String name;

    /** URL 友好标识。 */
    private final String slug;

    /** 所属类别标识列表。 */
    private final List<String> categoryIds;

    /** 颜色。 */
    private final String color;

    /** 描述。 */
    private final String description;

    /** 别名列表。 */
    private final List<String> aliases;

    /** 使用次数。 */
    private final int usageCount;

    /**
     * 构造标签详情结果。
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
     * @param aliases
     *        别名列表
     * @param usageCount
     *        使用次数
     */
    public TagDetailRpcApiResult(String id, String name, String slug, List<String> categoryIds, String color,
            String description, List<String> aliases, int usageCount) {
        this.id = id;
        this.name = name;
        this.slug = slug;
        this.categoryIds = categoryIds == null ? List.of() : List.copyOf(categoryIds);
        this.color = color;
        this.description = description;
        this.aliases = aliases == null ? List.of() : List.copyOf(aliases);
        this.usageCount = usageCount;
    }

    /** 获取标识。 */
    public String getId() {
        return id;
    }

    /** 获取名称。 */
    public String getName() {
        return name;
    }

    /** 获取 URL 友好标识。 */
    public String getSlug() {
        return slug;
    }

    /** 获取所属类别标识列表。 */
    public List<String> getCategoryIds() {
        return categoryIds;
    }

    /** 获取颜色。 */
    public String getColor() {
        return color;
    }

    /** 获取描述。 */
    public String getDescription() {
        return description;
    }

    /** 获取别名列表。 */
    public List<String> getAliases() {
        return aliases;
    }

    /** 获取使用次数。 */
    public int getUsageCount() {
        return usageCount;
    }

}