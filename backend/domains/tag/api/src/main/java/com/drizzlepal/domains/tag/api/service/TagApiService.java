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

    List<ApiTagCategoryTreeNodeResult> getTagCategoryTree();

    List<ApiTagCategoryTagTreeNodeResult> getTagCategoryTagTree();

    List<ApiTagCategoryTagTreeNodeResult> getTagCategoryTagTree(ApiGetTagCategoryTagTreeCommand command);

}
