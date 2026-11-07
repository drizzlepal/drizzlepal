package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.List;

import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.tool.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.tag.api.TagRpcApi;
import com.drizzlepal.domains.tag.api.command.GetTagCategoryTagTreeRpcApiCommand;
import com.drizzlepal.domains.tag.api.result.TagCategoryTagTreeNodeRpcApiResult;

@Component
public class ToolTagQueryInfraPort implements TagQueryPortDomainPort, InfrastructurePort {

    /** 工具域标签树只挂工具相关类别（tag seed: cat-tool）。 */
    private static final List<String> TOOL_TAG_CATEGORY_IDS = List.of("cat-tool");

    /** tag 域 RPC 接口，用于标签与类别树查询。 */
    @Resource
    private TagRpcApi tagApiService;

    @Override
    public List<TagInfoDomainValueObj> findByIds(List<String> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        return tagApiService.getTagsByIds(tagIds).stream().map(tag -> new TagInfoDomainValueObj(tag.getId(),
                tag.getName(), tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList();
    }

    @Override
    public List<TagCategoryNodeDomainValueObj> findTagTree() {
        return tagApiService.getTagCategoryTagTree(new GetTagCategoryTagTreeRpcApiCommand(TOOL_TAG_CATEGORY_IDS))
                .stream().map(this::toTagCategoryNode).toList();
    }

    private TagCategoryNodeDomainValueObj toTagCategoryNode(TagCategoryTagTreeNodeRpcApiResult node) {
        return new TagCategoryNodeDomainValueObj(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getDescription(), node.getChildren().stream().map(this::toTagCategoryNode).toList(),
                node.getTags().stream().map(tag -> new TagInfoDomainValueObj(tag.getId(), tag.getName(),
                        tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList());
    }

}
