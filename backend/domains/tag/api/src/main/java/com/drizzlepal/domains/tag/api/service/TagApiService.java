package com.drizzlepal.domains.tag.api.service;

import java.util.List;

import com.drizzlepal.domains.common.api.service.ApiService;
import com.drizzlepal.domains.tag.api.command.ApiGetTagByIdCommand;
import com.drizzlepal.domains.tag.api.result.ApiTagCategoryTagTreeNodeResult;
import com.drizzlepal.domains.tag.api.result.ApiTagCategoryTreeNodeResult;
import com.drizzlepal.domains.tag.api.result.ApiTagResult;

public interface TagApiService extends ApiService {

    ApiTagResult getTagById(ApiGetTagByIdCommand command);

    List<ApiTagResult> getTagsByIds(List<String> ids);

    List<ApiTagCategoryTreeNodeResult> getTagCategoryTree();

    List<ApiTagCategoryTagTreeNodeResult> getTagCategoryTagTree();

}
