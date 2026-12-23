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

    /** 保存标签。 */
    TagDomainAggregate save(TagDomainAggregate tag);

    /** 按 ID 查找标签。 */
    Optional<TagDomainAggregate> findById(TagIdDomainValueObj id);

    /** 查找所有标签。 */
    List<TagDomainAggregate> findAll();

    /** 按类别 ID 查找标签列表。 */
    List<TagDomainAggregate> findByCategoryId(TagCategoryIdDomainValueObj categoryId);

    /** 判断名称是否已存在（排除指定 ID）。 */
    boolean existsByNameAndIdNot(String name, TagIdDomainValueObj id);

    /** 判断 slug 是否已存在（排除指定 ID）。 */
    boolean existsBySlugAndIdNot(String slug, TagIdDomainValueObj id);

    /** 判断别名是否已存在（排除指定 ID）。 */
    boolean existsByAliasAndIdNot(String alias, TagIdDomainValueObj id);

    /** 查询除指定 ID 外所有标签已使用的颜色（不含空值）。 */
    List<String> findColorsByIdNot(TagIdDomainValueObj id);

    /** 按别名查找标签。 */
    Optional<TagDomainAggregate> findByAlias(String alias);

    /** 判断是否存在于任意类别中。 */
    boolean existsByAnyCategoryId(TagCategoryIdDomainValueObj categoryId);

    /** 按标签 ID 查找类别 ID 集合。 */
    Set<TagCategoryIdDomainValueObj> findCategoryIdsByTagId(TagIdDomainValueObj id);

    /** 按标签 ID 查找别名集合。 */
    Set<String> findAliasesByTagId(TagIdDomainValueObj id);

    /** 回写标签使用次数（冗余计数，由应用层经引用端口统计后调用）。
     *
     * @param id
     *        标签标识
     * @param usageCount
     *        使用次数
     */
    void updateUsageCount(TagIdDomainValueObj id, int usageCount);

    /** 按 ID 删除标签。 */
    void deleteById(TagIdDomainValueObj id);

    /** 分页查找标签。 */
    PageResult<TagDomainAggregate> findPage(int page, int size, String keyword, TagCategoryIdDomainValueObj categoryId,
            Boolean selfOnly, String operatorId, Set<String> blackCategoryIds, Set<String> whiteCategoryIds,
            Set<String> blackTagIds, Set<String> whiteTagIds);

    /** 按 ID 批量查找标签。 */
    List<TagDomainAggregate> findByIds(List<TagIdDomainValueObj> ids);
}
