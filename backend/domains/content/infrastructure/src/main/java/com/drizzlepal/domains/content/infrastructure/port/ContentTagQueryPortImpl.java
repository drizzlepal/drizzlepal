package com.drizzlepal.domains.content.infrastructure.port;

import java.util.List;

import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.content.domain.model.valueobject.TagCategoryNode;
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfo;
import com.drizzlepal.domains.content.domain.port.TagQueryPort;
import com.drizzlepal.domains.tag.api.command.ApiGetTagCategoryTagTreeCommand;
import com.drizzlepal.domains.tag.api.result.ApiTagCategoryTagTreeNodeResult;
import com.drizzlepal.domains.tag.api.service.TagApiService;

@Component
public class ContentTagQueryPortImpl implements TagQueryPort {

    /** 内容域标签树只挂内容相关类别（tag seed: cat-content），排除系统权限类（cat-perm）。 */
    private static final List<String> CONTENT_TAG_CATEGORY_IDS = List.of("cat-content");

    @Resource
    private TagApiService tagApiService;

    @Override
    public List<TagInfo> findByIds(List<String> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        try {
            return tagApiService.getTagMetadataByIds(tagIds).stream().map(tag -> new TagInfo(tag.getId(), tag.getName(),
                    tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    @Override
    public List<TagCategoryNode> findTagTree() {
        try {
            return tagApiService
                    .getTagCategoryTagTree(new ApiGetTagCategoryTagTreeCommand(CONTENT_TAG_CATEGORY_IDS)).stream()
                    .map(this::toTagCategoryNode).toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    private TagCategoryNode toTagCategoryNode(ApiTagCategoryTagTreeNodeResult node) {
        return new TagCategoryNode(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getDescription(), node.getChildren().stream().map(this::toTagCategoryNode).toList(),
                node.getTags().stream().map(tag -> new TagInfo(tag.getId(), tag.getName(), tag.getCategoryIds(),
                        tag.getColor(), tag.getDescription())).toList());
    }

}
