package com.drizzlepal.domains.tag.infrastructure.api;

import java.util.List;

import org.apache.dubbo.config.annotation.DubboService;

import com.drizzlepal.domains.tag.api.command.ApiGetTagByIdCommand;
import com.drizzlepal.domains.tag.api.result.ApiTagCategoryTagTreeNodeResult;
import com.drizzlepal.domains.tag.api.result.ApiTagCategoryTreeNodeResult;
import com.drizzlepal.domains.tag.api.result.ApiTagResult;
import com.drizzlepal.domains.tag.api.service.TagApiService;
import com.drizzlepal.domains.tag.application.admin.TagAdminService;
import com.drizzlepal.domains.tag.application.admin.TagCategoryAdminService;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTagTreeNode;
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
        return toResult(tagAdminService.findById(command.getId()));
    }

    @Override
    public List<ApiTagResult> getTagsByIds(List<String> ids) {
        return tagAdminService.findByIds(ids).stream().map(this::toResult).toList();
    }

    @Override
    public List<ApiTagCategoryTreeNodeResult> getTagCategoryTree() {
        return tagCategoryAdminService.findTree().stream().map(this::toTreeResult).toList();
    }

    @Override
    public List<ApiTagCategoryTagTreeNodeResult> getTagCategoryTagTree() {
        return tagCategoryAdminService.findTagTree().stream().map(this::toTagTreeResult).toList();
    }

    private ApiTagResult toResult(TagResult result) {
        return new ApiTagResult(result.getId(), result.getName(), result.getCategoryId(), result.getColor(),
                result.getDescription());
    }

    private ApiTagCategoryTreeNodeResult toTreeResult(TagCategoryTreeNode node) {
        return new ApiTagCategoryTreeNodeResult(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getDescription(), node.getChildren().stream().map(this::toTreeResult).toList());
    }

    private ApiTagCategoryTagTreeNodeResult toTagTreeResult(TagCategoryTagTreeNode node) {
        return new ApiTagCategoryTagTreeNodeResult(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getDescription(), node.getChildren().stream().map(this::toTagTreeResult).toList(),
                node.getTags().stream().map(this::toResult).toList());
    }

}
