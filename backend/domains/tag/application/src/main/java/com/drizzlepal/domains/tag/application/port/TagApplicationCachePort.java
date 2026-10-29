package com.drizzlepal.domains.tag.application.port;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.tag.application.dto.TagCategoryTagTreeNode;
import com.drizzlepal.domains.tag.application.dto.TagCategoryTreeNode;
import com.drizzlepal.domains.tag.application.dto.TagResult;

public interface TagApplicationCachePort {

    Optional<TagResult> get(String itemKey, Class<TagResult> class1);

    void put(String itemKey, TagResult loaded);

    Optional<Object> getCategoryTreeCache(String operatorId, Class<Object> class1);

    void putCategoryTreeCache(String operatorId, List<TagCategoryTreeNode> tree);

    Optional<Object> getTagTreeCache(String operatorId, Class<Object> class1);

    void putTagTreeCache(String operatorId, List<TagCategoryTagTreeNode> tree);

}
