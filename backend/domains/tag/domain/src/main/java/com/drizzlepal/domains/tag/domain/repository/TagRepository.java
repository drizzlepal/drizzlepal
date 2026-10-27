package com.drizzlepal.domains.tag.domain.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;

public interface TagRepository extends DomainRepository {

    Tag save(Tag tag);

    Optional<Tag> findById(TagId id);

    List<Tag> findAll();

    List<Tag> findByCategoryId(TagCategoryId categoryId);

    boolean existsByNameAndIdNot(String name, TagId id);

    boolean existsBySlugAndIdNot(String slug, TagId id);

    boolean existsByAliasAndIdNot(String alias, TagId id);

    Optional<Tag> findByAlias(String alias);

    boolean existsByAnyCategoryId(TagCategoryId categoryId);

    Set<TagCategoryId> findCategoryIdsByTagId(TagId id);

    Set<String> findAliasesByTagId(TagId id);

    /**
     * 回写标签使用次数（冗余计数，由应用层经引用端口统计后调用）。
     *
     * @param id         标签标识
     * @param usageCount 使用次数
     */
    void updateUsageCount(TagId id, int usageCount);

    void deleteById(TagId id);

    PageResult<Tag> findPage(int page, int size, String keyword, TagCategoryId categoryId, Boolean selfOnly,
            String operatorId, Set<String> blackCategoryIds, Set<String> whiteCategoryIds, Set<String> blackTagIds,
            Set<String> whiteTagIds);

    List<Tag> findByIds(List<TagId> ids);
}
