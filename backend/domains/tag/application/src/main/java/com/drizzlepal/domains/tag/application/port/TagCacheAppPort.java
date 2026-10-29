package com.drizzlepal.domains.tag.application.port;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.tag.application.dto.TagCategoryTagNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagAppDto;
import com.drizzlepal.domains.common.application.port.ApplicationPort;

public interface TagCacheAppPort extends ApplicationPort {

    Optional<TagAppDto> get(String itemKey, Class<TagAppDto> class1);

    void put(String itemKey, TagAppDto loaded);

    Optional<Object> getCategoryTreeCache(String operatorId, Class<Object> class1);

    void putCategoryTreeCache(String operatorId, List<TagCategoryNodeAppDto> tree);

    Optional<Object> getTagTreeCache(String operatorId, Class<Object> class1);

    void putTagTreeCache(String operatorId, List<TagCategoryTagNodeAppDto> tree);

}
