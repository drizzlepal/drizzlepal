package com.drizzlepal.domains.tag.domain.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagIdDomainValueObj;

public interface TagRepositoryDomainRepository extends DomainRepository {

    TagDomainAggregate save(TagDomainAggregate tag);

    Optional<TagDomainAggregate> findById(TagIdDomainValueObj id);

    List<TagDomainAggregate> findAll();

    List<TagDomainAggregate> findByCategoryId(TagCategoryIdDomainValueObj categoryId);

    boolean existsByNameAndIdNot(String name, TagIdDomainValueObj id);

    boolean existsBySlugAndIdNot(String slug, TagIdDomainValueObj id);

    boolean existsByAliasAndIdNot(String alias, TagIdDomainValueObj id);

    Optional<TagDomainAggregate> findByAlias(String alias);

    boolean existsByAnyCategoryId(TagCategoryIdDomainValueObj categoryId);

    Set<TagCategoryIdDomainValueObj> findCategoryIdsByTagId(TagIdDomainValueObj id);

    Set<String> findAliasesByTagId(TagIdDomainValueObj id);

    /**
     * 回写标签使用次数（冗余计数，由应用层经引用端口统计后调用）。
     *
     * @param id
     *        标签标识
     * @param usageCount
     *        使用次数
     */
    void updateUsageCount(TagIdDomainValueObj id, int usageCount);

    void deleteById(TagIdDomainValueObj id);

    PageResult<TagDomainAggregate> findPage(int page, int size, String keyword, TagCategoryIdDomainValueObj categoryId,
            Boolean selfOnly, String operatorId, Set<String> blackCategoryIds, Set<String> whiteCategoryIds,
            Set<String> blackTagIds, Set<String> whiteTagIds);

    List<TagDomainAggregate> findByIds(List<TagIdDomainValueObj> ids);
}
