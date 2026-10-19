package com.drizzlepal.domains.tag.api.service;

import java.util.List;

import com.drizzlepal.domains.common.api.service.ApiService;
import com.drizzlepal.domains.tag.api.command.ApiGetTagByIdCommand;
import com.drizzlepal.domains.tag.api.command.ApiGetTagCategoryTagTreeCommand;
import com.drizzlepal.domains.tag.api.result.ApiTagCategoryTagTreeNodeResult;
import com.drizzlepal.domains.tag.api.result.ApiTagCategoryTreeNodeResult;
import com.drizzlepal.domains.tag.api.result.ApiTagDetailResult;

public interface TagApiService extends ApiService {

    ApiTagDetailResult getTagById(ApiGetTagByIdCommand command);

    List<ApiTagDetailResult> getTagsByIds(List<String> ids);

    /**
     * 跨域标签元数据读取：按 id 批量返回标签展示信息。
     * 与 {@link #getTagsByIds(List)} 不同，本方法不做操作者提取与授权检查，
     * 供调用方在自己的聚合层授权后使用（示例：内容域匿名公开列表）。
     */
    List<ApiTagDetailResult> getTagMetadataByIds(List<String> ids);

    List<ApiTagCategoryTreeNodeResult> getTagCategoryTree();

    List<ApiTagCategoryTagTreeNodeResult> getTagCategoryTagTree();

    List<ApiTagCategoryTagTreeNodeResult> getTagCategoryTagTree(ApiGetTagCategoryTagTreeCommand command);

}
