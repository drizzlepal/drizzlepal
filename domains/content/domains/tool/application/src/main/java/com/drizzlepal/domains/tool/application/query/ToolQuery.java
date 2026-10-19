package com.drizzlepal.domains.tool.application.query;

import java.util.List;

import com.drizzlepal.domains.common.application.query.ApplicationQuery;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.tool.domain.model.aggregate.Tool;

/** 工具读侧抽象。 */
public interface ToolQuery extends ApplicationQuery {

    /**
     * 按标识查询工具。
     *
     * @param id
     *        工具标识
     * @return 工具聚合
     */
    Tool findById(String id);

    /**
     * 分页查询工具。
     *
     * @param page
     *        页码
     * @param size
     *        每页数量
     * @param keyword
     *        关键字（匹配名称/编码/描述）
     * @param category
     *        类别（可空）
     * @param enabledOnly
     *        是否仅返回启用工具
     * @param tagIds
     *        标签过滤（可空）
     * @return 工具分页
     */
    PageResult<Tool> findPage(int page, int size, String keyword, String category, boolean enabledOnly,
            List<String> tagIds);

}
