package com.drizzlepal.domains.tag.infrastructure.api;

import java.util.List;

import org.apache.dubbo.config.annotation.DubboService;

import com.drizzlepal.domains.tag.api.command.ApiGetTagByIdCommand;
import com.drizzlepal.domains.tag.api.result.ApiTagCategoryTreeNodeResult;
import com.drizzlepal.domains.tag.api.result.ApiTagResult;
import com.drizzlepal.domains.tag.api.service.TagApiService;
import com.drizzlepal.domains.tag.application.admin.TagAdminService;
import com.drizzlepal.domains.tag.application.admin.TagCategoryAdminService;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTreeNode;
import com.drizzlepal.domains.tag.application.admin.result.TagResult;

@DubboService
public class TagApiServiceFacade implements TagApiService {

    private final TagAdminService tagAdminService;
    private final TagCategoryAdminService tagCategoryAdminService;

    public TagApiServiceFacade(TagAdminService tagAdminService, TagCategoryAdminService tagCategoryAdminService) {
        this.tagAdminService = tagAdminService;
        this.tagCategoryAdminService = tagCategoryAdminService;
    }

    @Override
    public ApiTagResult getTagById(ApiGetTagByIdCommand command) {
        TagResult result = tagAdminService.findById(command.getId());
        return new ApiTagResult(result.getId(), result.getName(), result.getCategoryId(), result.getColor(),
                result.getDescription());
    }

    @Override
    public List<ApiTagCategoryTreeNodeResult> getTagCategoryTree() {
        return tagCategoryAdminService.findTree().stream().map(this::toTreeResult).toList();
    }

    private ApiTagCategoryTreeNodeResult toTreeResult(TagCategoryTreeNode node) {
        return new ApiTagCategoryTreeNodeResult(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getDescription(), node.getChildren().stream().map(this::toTreeResult).toList());
    }

}
