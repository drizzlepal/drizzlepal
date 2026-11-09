package com.drizzlepal.domains.tag.application.port;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.tag.application.dto.TagCategoryTagNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagAppDto;
import com.drizzlepal.domains.common.application.port.ApplicationPort;

public interface TagCacheAppPort extends ApplicationPort {

    /** 从缓存获取标签。 */
    Optional<TagAppDto> get(String itemKey, Class<TagAppDto> class1);

    /** 将标签写入缓存。 */
    void put(String itemKey, TagAppDto loaded);

    /** 从缓存获取标签类别树。 */
    Optional<Object> getCategoryTreeCache(String operatorId, Class<Object> class1);

    /** 将标签类别树写入缓存。 */
    void putCategoryTreeCache(String operatorId, List<TagCategoryNodeAppDto> tree);

    /** 从缓存获取标签树。 */
    Optional<Object> getTagTreeCache(String operatorId, Class<Object> class1);

    /** 将标签树写入缓存。 */
    void putTagTreeCache(String operatorId, List<TagCategoryTagNodeAppDto> tree);

}
