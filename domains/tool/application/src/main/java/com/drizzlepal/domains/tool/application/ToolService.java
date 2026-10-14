package com.drizzlepal.domains.tool.application;

import java.util.List;
import java.util.Map;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.tool.application.result.ToolResult;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagCategoryNode;

/** 工具用户侧应用服务：工具箱浏览、搜索与实际计算执行。 */
public interface ToolService extends ApplicationService {

    /**
     * 分页搜索工具（仅启用工具，供工具箱无限滚动）。
     *
     * @param pageable
     *        分页参数
     * @param keyword
     *        关键字
     * @param category
     *        类别过滤
     * @param tagIds
     *        标签过滤
     * @param operatorId
     *        操作人
     * @return 工具分页
     */
    PageResult<ToolResult> page(Pageable pageable, String keyword, String category, List<String> tagIds,
            String operatorId);

    /**
     * 按编码查询启用工具详情。
     *
     * @param code
     *        工具编码
     * @param operatorId
     *        操作人
     * @return 工具结果
     */
    ToolResult findByCode(String code, String operatorId);

    /**
     * 执行工具计算。
     *
     * @param code
     *        工具编码
     * @param params
     *        输入参数
     * @param operatorId
     *        操作人
     * @return 输出结果
     */
    Map<String, Object> execute(String code, Map<String, Object> params, String operatorId);

    /**
     * 查询工具标签树（限定「工具相关」类别子树）。
     *
     * @return 标签类别树
     */
    List<TagCategoryNode> getTagTree();

}
