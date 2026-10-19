package com.drizzlepal.domains.tag.infrastructure.api;

import java.util.List;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.api.service.AbstractApiService;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.tag.api.command.ApiGetTagByIdCommand;
import com.drizzlepal.domains.tag.api.command.ApiGetTagCategoryTagTreeCommand;
import com.drizzlepal.domains.tag.api.result.ApiTagCategoryTagTreeNodeResult;
import com.drizzlepal.domains.tag.api.result.ApiTagCategoryTreeNodeResult;
import com.drizzlepal.domains.tag.api.result.ApiTagDetailResult;
import com.drizzlepal.domains.tag.api.result.ApiTagResult;
import com.drizzlepal.domains.tag.api.service.TagApiService;
import com.drizzlepal.domains.tag.application.admin.TagAdminService;
import com.drizzlepal.domains.tag.application.admin.TagCategoryAdminService;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTagTreeNode;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTreeNode;
import com.drizzlepal.domains.tag.application.admin.result.TagResult;

@Component
@DubboService
public class TagApiServiceImpl extends AbstractApiService implements TagApiService {

    private final TagAdminService tagAdminService;
    private final TagCategoryAdminService tagCategoryAdminService;
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造标签 API 服务实现。
     *
     * @param tagAdminService
     *        标签管理服务
     * @param tagCategoryAdminService
     *        标签类别管理服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public TagApiServiceImpl(TagAdminService tagAdminService, TagCategoryAdminService tagCategoryAdminService,
            TokenContextProvider tokenContextProvider) {
        this.tagAdminService = tagAdminService;
        this.tagCategoryAdminService = tagCategoryAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public ApiTagDetailResult getTagById(ApiGetTagByIdCommand command) {
        return toDetailResult(tagAdminService.findById(command.getId(), currentUserId()));
    }

    @Override
    public List<ApiTagDetailResult> getTagsByIds(List<String> ids) {
        return tagAdminService.findByIds(ids, currentUserId()).stream().map(this::toDetailResult).toList();
    }

    @Override
    public List<ApiTagDetailResult> getTagMetadataByIds(List<String> ids) {
        return tagAdminService.findMetadataByIds(ids).stream().map(this::toDetailResult).toList();
    }

    @Override
    public List<ApiTagCategoryTreeNodeResult> getTagCategoryTree() {
        return tagCategoryAdminService.findTree(currentUserId()).stream().map(this::toTreeResult).toList();
    }

    @Override
    public List<ApiTagCategoryTagTreeNodeResult> getTagCategoryTagTree() {
        return tagCategoryAdminService.findTagTree(currentUserId()).stream().map(this::toTagTreeResult).toList();
    }

    @Override
    public List<ApiTagCategoryTagTreeNodeResult> getTagCategoryTagTree(ApiGetTagCategoryTagTreeCommand command) {
        return tagCategoryAdminService.findTagTree(currentUserId(), command.getCategoryIds()).stream()
                .map(this::toTagTreeResult).toList();
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private ApiTagResult toResult(TagResult result) {
        return new ApiTagResult(result.getId(), result.getName(), result.getSlug(), result.getCategoryIds(),
                result.getColor(), result.getDescription());
    }

    private ApiTagDetailResult toDetailResult(TagResult result) {
        return new ApiTagDetailResult(result.getId(), result.getName(), result.getSlug(), result.getCategoryIds(),
                result.getColor(), result.getDescription(), result.getAliases(), result.getUsageCount());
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
