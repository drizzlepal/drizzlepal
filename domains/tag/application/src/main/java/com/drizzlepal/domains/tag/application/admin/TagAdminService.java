package com.drizzlepal.domains.tag.application.admin;

import com.drizzlepal.domains.tag.application.admin.command.CreateTagCommand;
import com.drizzlepal.domains.tag.application.admin.command.MergeTagCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCommand;
import com.drizzlepal.domains.tag.application.admin.result.TagResult;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.structure.Pageable;

import java.util.List;

public interface TagAdminService extends ApplicationService {

    TagResult create(CreateTagCommand command, String operatorId);

    TagResult update(UpdateTagCommand command, String operatorId);

    TagResult findById(String id, String operatorId);

    List<TagResult> findByIds(List<String> ids, String operatorId);

    /**
     * 跨域标签元数据读取：按 id 批量返回标签展示信息（名称/颜色/类别等），
     * 不做操作者授权与数据范围过滤——读权由调用方在其聚合层判定。
     */
    List<TagResult> findMetadataByIds(List<String> ids);

    PageResult<TagResult> page(Pageable pageable, String keyword, String categoryId, String operatorId);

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
    TagResult merge(MergeTagCommand command, String operatorId);

}
