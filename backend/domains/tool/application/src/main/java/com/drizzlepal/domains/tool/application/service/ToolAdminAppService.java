package com.drizzlepal.domains.tool.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tool.application.dto.CreateToolAppDto;
import com.drizzlepal.domains.tool.application.dto.ToolAppDto;
import com.drizzlepal.domains.tool.application.dto.UpdateToolAppDto;

/** 工具管理应用服务：工具信息编辑、状态管理与标签分配。 */
public interface ToolAdminAppService extends ApplicationService {

    /**
     * 创建工具。
     *
     * @param command
     *        创建命令
     * @param operatorId
     *        操作人
     * @return 工具结果
     */
    ToolAppDto create(CreateToolAppDto command, String operatorId);

    /**
     * 更新工具（含信息编辑、状态与标签分配）。
     *
     * @param command
     *        更新命令
     * @param operatorId
     *        操作人
     * @return 工具结果
     */
    ToolAppDto update(UpdateToolAppDto command, String operatorId);

    /**
     * 按标识查询工具详情。
     *
     * @param id
     *        工具标识
     * @param operatorId
     *        操作人
     * @return 工具结果
     */
    ToolAppDto findById(String id, String operatorId);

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
    PageResult<ToolAppDto> page(Pageable pageable, String keyword, String category, String operatorId);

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
