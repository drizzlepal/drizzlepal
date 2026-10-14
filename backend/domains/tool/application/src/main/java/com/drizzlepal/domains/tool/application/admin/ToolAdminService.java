package com.drizzlepal.domains.tool.application.admin;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.tool.application.command.CreateToolCommand;
import com.drizzlepal.domains.tool.application.command.UpdateToolCommand;
import com.drizzlepal.domains.tool.application.result.ToolResult;

/** 工具管理应用服务：工具信息编辑、状态管理与标签分配。 */
public interface ToolAdminService extends ApplicationService {

    /**
     * 创建工具。
     *
     * @param command
     *        创建命令
     * @param operatorId
     *        操作人
     * @return 工具结果
     */
    ToolResult create(CreateToolCommand command, String operatorId);

    /**
     * 更新工具（含信息编辑、状态与标签分配）。
     *
     * @param command
     *        更新命令
     * @param operatorId
     *        操作人
     * @return 工具结果
     */
    ToolResult update(UpdateToolCommand command, String operatorId);

    /**
     * 按标识查询工具详情。
     *
     * @param id
     *        工具标识
     * @param operatorId
     *        操作人
     * @return 工具结果
     */
    ToolResult findById(String id, String operatorId);

    /**
     * 分页查询工具（管理侧，含停用工具）。
     *
     * @param pageable
     *        分页参数
     * @param keyword
     *        关键字
     * @param category
     *        类别过滤
     * @param operatorId
     *        操作人
     * @return 工具分页
     */
    PageResult<ToolResult> page(Pageable pageable, String keyword, String category, String operatorId);

    /**
     * 删除工具（内置工具受权限保护）。
     *
     * @param id
     *        工具标识
     * @param operatorId
     *        操作人
     */
    void delete(String id, String operatorId);

}
