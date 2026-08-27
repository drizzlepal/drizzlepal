package com.drizzlepal.domains.auth.infrastructure.port;

import java.util.List;

import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.domain.port.CategoryInfo;
import com.drizzlepal.domains.auth.domain.port.TagInfo;
import com.drizzlepal.domains.auth.domain.port.TagQueryPort;
import com.drizzlepal.domains.tag.api.result.ApiTagCategoryTreeNodeResult;
import com.drizzlepal.domains.tag.api.service.TagApiService;

@Component
public class TagQueryPortImpl implements TagQueryPort {

    @DubboReference(check = false)
    private TagApiService tagApiService;

    @Override
    public List<TagInfo> findByIds(List<String> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        return tagApiService.getTagsByIds(tagIds).stream().map(tag -> new TagInfo(tag.getId(), tag.getName(),
                tag.getCategoryId(), tag.getColor(), tag.getDescription())).toList();
    }

    @Override
    public List<CategoryInfo> findCategoryTree() {
        return tagApiService.getTagCategoryTree().stream().map(this::toCategoryInfo).toList();
    }

    private CategoryInfo toCategoryInfo(ApiTagCategoryTreeNodeResult node) {
        return new CategoryInfo(node.getId(), node.getName(), node.getParentId(),
                node.getChildren().stream().map(this::toCategoryInfo).toList());
    }

}
