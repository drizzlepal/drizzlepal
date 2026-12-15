package com.drizzlepal.domains.tag.infrastructure.api;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi;

import java.util.List;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.annotation.RequirePermission;

import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.tag.api.TagRpcApi;
import com.drizzlepal.domains.tag.api.command.GetTagByIdRpcApiCommand;
import com.drizzlepal.domains.tag.api.command.GetTagCategoryTagTreeRpcApiCommand;
import com.drizzlepal.domains.tag.api.result.TagCategoryTagTreeNodeRpcApiResult;
import com.drizzlepal.domains.tag.api.result.TagCategoryTreeNodeRpcApiResult;
import com.drizzlepal.domains.tag.api.result.TagDetailRpcApiResult;
import com.drizzlepal.domains.tag.api.result.TagRpcApiResult;
import com.drizzlepal.domains.tag.application.dto.TagCategoryTagNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagAppDto;
import com.drizzlepal.domains.tag.application.service.TagAppService;
import com.drizzlepal.domains.tag.application.service.TagCategoryAppService;

@Component
@DubboService
public class TagInfraApi implements TagRpcApi, InfrastructureApi {

    /**
     * 标签管理应用服务。
     */
    private final TagAppService tagAdminService;
    /**
     * 标签类别管理应用服务。
     */
    private final TagCategoryAppService tagCategoryAdminService;
    /**
     * 令牌上下文提供者，用于获取当前操作用户身份。
     */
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
    public TagInfraApi(TagAppService tagAdminService, TagCategoryAppService tagCategoryAdminService,
            TokenContextProvider tokenContextProvider) {
        this.tagAdminService = tagAdminService;
        this.tagCategoryAdminService = tagCategoryAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.tags.detail")
    public TagDetailRpcApiResult getTagById(GetTagByIdRpcApiCommand command) {
        return toDetailResult(tagAdminService.findById(command.getId(), currentUserId()));
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.tags.all")
    public List<TagDetailRpcApiResult> getTagsByIds(List<String> ids) {
        return tagAdminService.findByIds(ids, currentUserId()).stream().map(this::toDetailResult).toList();
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.tag-metadata.read")
    public List<TagDetailRpcApiResult> getTagMetadataByIds(List<String> ids) {
        return tagAdminService.findMetadataByIds(ids).stream().map(this::toDetailResult).toList();
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.tag-categories.tree")
    public List<TagCategoryTreeNodeRpcApiResult> getTagCategoryTree() {
        return tagCategoryAdminService.findTree(currentUserId()).stream().map(this::toTreeResult).toList();
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.tag-categories.tree")
    public List<TagCategoryTagTreeNodeRpcApiResult> getTagCategoryTagTree() {
        return tagCategoryAdminService.findTagTree(currentUserId()).stream().map(this::toTagTreeResult).toList();
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.tag-categories.tree")
    public List<TagCategoryTagTreeNodeRpcApiResult> getTagCategoryTagTree(GetTagCategoryTagTreeRpcApiCommand command) {
        return tagCategoryAdminService.findTagTree(currentUserId(), command.getCategoryIds()).stream()
                .map(this::toTagTreeResult).toList();
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private TagRpcApiResult toResult(TagAppDto result) {
        return new TagRpcApiResult(result.getId(), result.getName(), result.getSlug(), result.getCategoryIds(),
                result.getColor(), result.getDescription());
    }

    private TagDetailRpcApiResult toDetailResult(TagAppDto result) {
        return new TagDetailRpcApiResult(result.getId(), result.getName(), result.getSlug(), result.getCategoryIds(),
                result.getColor(), result.getDescription(), result.getAliases(), result.getUsageCount());
    }

    private TagCategoryTreeNodeRpcApiResult toTreeResult(TagCategoryNodeAppDto node) {
        return new TagCategoryTreeNodeRpcApiResult(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getDescription(), node.getChildren().stream().map(this::toTreeResult).toList());
    }

    private TagCategoryTagTreeNodeRpcApiResult toTagTreeResult(TagCategoryTagNodeAppDto node) {
        return new TagCategoryTagTreeNodeRpcApiResult(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getDescription(), node.getChildren().stream().map(this::toTagTreeResult).toList(),
                node.getTags().stream().map(this::toResult).toList());
    }

}
