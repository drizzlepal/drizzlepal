package com.drizzlepal.domains.content.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.List;

import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.content.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.content.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.tag.api.TagRpcApi;
import com.drizzlepal.domains.tag.api.command.GetTagCategoryTagTreeRpcApiCommand;
import com.drizzlepal.domains.tag.api.result.TagCategoryTagTreeNodeRpcApiResult;

@Component
public class ContentTagQueryInfraPort implements TagQueryPortDomainPort, InfrastructurePort {

    /** 内容域标签树只挂内容相关类别（tag seed: cat-content），排除系统权限类（cat-perm）。 */
    private static final List<String> CONTENT_TAG_CATEGORY_IDS = List.of("cat-content");

    @Resource
    private TagRpcApi tagApiService;

    @Override
    public List<TagInfoDomainValueObj> findByIds(List<String> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        try {
            return tagApiService.getTagMetadataByIds(tagIds).stream().map(tag -> new TagInfoDomainValueObj(tag.getId(),
                    tag.getName(), tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    @Override
    public List<TagCategoryNodeDomainValueObj> findTagTree() {
        try {
            return tagApiService.getTagCategoryTagTree(new GetTagCategoryTagTreeRpcApiCommand(CONTENT_TAG_CATEGORY_IDS))
                    .stream().map(this::toTagCategoryNode).toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    private TagCategoryNodeDomainValueObj toTagCategoryNode(TagCategoryTagTreeNodeRpcApiResult node) {
        return new TagCategoryNodeDomainValueObj(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getDescription(), node.getChildren().stream().map(this::toTagCategoryNode).toList(),
                node.getTags().stream().map(tag -> new TagInfoDomainValueObj(tag.getId(), tag.getName(),
                        tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList());
    }

}
