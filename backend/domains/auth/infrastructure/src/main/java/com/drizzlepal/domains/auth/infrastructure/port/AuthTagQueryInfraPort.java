package com.drizzlepal.domains.auth.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.List;

import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.domain.model.valueobject.CategoryInfoDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.tag.api.TagRpcApi;
import com.drizzlepal.domains.tag.api.result.TagCategoryTreeNodeRpcApiResult;

@Component
public class AuthTagQueryInfraPort implements TagQueryPortDomainPort, InfrastructurePort {

    /** tag 域 RPC 门面（查询标签与标签类别树）。 */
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
    public List<CategoryInfoDomainValueObj> findCategoryTree() {
        return tagApiService.getTagCategoryTree().stream().map(this::toCategoryInfo).toList();
    }

    private CategoryInfoDomainValueObj toCategoryInfo(TagCategoryTreeNodeRpcApiResult node) {
        return new CategoryInfoDomainValueObj(node.getId(), node.getName(), node.getParentId(),
                node.getChildren().stream().map(this::toCategoryInfo).toList());
    }

}
