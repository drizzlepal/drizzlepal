package com.drizzlepal.domains.tag.application.service;

import com.drizzlepal.domains.tag.application.dto.CreateTagAppDto;
import com.drizzlepal.domains.tag.application.dto.MergeTagAppDto;
import com.drizzlepal.domains.tag.application.dto.TagAppDto;
import com.drizzlepal.domains.tag.application.dto.UpdateTagAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.repository.Pageable;

import java.util.List;

public interface TagAppService extends ApplicationService {

    /** 创建标签。 */
    TagAppDto create(CreateTagAppDto command, String operatorId);

    /** 更新标签。 */
    TagAppDto update(UpdateTagAppDto command, String operatorId);

    /** 按 ID 查找标签。 */
    TagAppDto findById(String id, String operatorId);

    /** 按 ID 批量查找标签。 */
    List<TagAppDto> findByIds(List<String> ids, String operatorId);

    /** 跨域标签元数据读取：按 id 批量返回标签展示信息（名称/颜色/类别等）， 不做操作者授权与数据范围过滤——读权由调用方在其聚合层判定。
     */
    List<TagAppDto> findMetadataByIds(List<String> ids);

    /** 分页查询标签。 */
    PageResult<TagAppDto> page(Pageable pageable, String keyword, String categoryId, String operatorId);

    /** 按 ID 删除标签。 */
    void delete(String id, String operatorId);

    /**
     * 合并标签：把源标签合并进目标标签（类别/别名并入目标，跨域引用重映射，源标签软删除）。
     *
     * @param command
     *        合并命令
     * @param operatorId
     *        操作人
     * @return 合并后的目标标签结果
     */
    TagAppDto merge(MergeTagAppDto command, String operatorId);

    /**
     * 按各引用域的实际引用数重算全部标签的使用次数。
     *
     * <p>
     * {@code tag.usage_count} 是冗余列，写入路径分散在内容/工具/日程/权限四个域，
     * 只在迁移脚本里校正过一次，因此需要按引用域重新聚合。
     * </p>
     *
     * @param operatorId
     *        操作人；为 {@code null} 表示系统调度触发，不做权限校验
     * @return 实际被修正的标签数量
     */
    int recalcUsageCounts(String operatorId);

}
