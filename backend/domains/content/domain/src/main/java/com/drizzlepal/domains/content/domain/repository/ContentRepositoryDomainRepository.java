package com.drizzlepal.domains.content.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.content.domain.model.aggregate.ContentDomainAggregate;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIdDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

public interface ContentRepositoryDomainRepository extends DomainRepository {

    ContentDomainAggregate save(ContentDomainAggregate content);

    /**
     * 原子自增内容热度（阅览计数）：仅更新 heat_score 一列，不整行保存、不触碰 updated_at/updated_by。
     *
     * @param id
     *        内容标识
     */
    void increaseHeatScore(ContentIdDomainValueObj id);

    Optional<ContentDomainAggregate> findById(ContentIdDomainValueObj id);

    void deleteById(ContentIdDomainValueObj id);

    List<ContentDomainAggregate> findByIds(List<ContentIdDomainValueObj> ids);

    PageResult<ContentDomainAggregate> findPage(int page, int size, String keyword, String type, List<String> tagIds,
            String ownerId);

    /**
     * 按标题模糊匹配查询内容（附件管理页关键字筛选内容标题使用）。
     *
     * @param keyword
     *        关键字（标题模糊匹配，大小写不敏感；可为 null）
     * @return 标题命中的内容列表
     */
    List<ContentDomainAggregate> findByTitleLike(String keyword);

    /**
     * 公开分页查询：不按归属过滤，仅返回已发布且公开可见的内容（匿名访客阅读语义）。
     *
     * @param page
     *        页码
     * @param size
     *        每页大小
     * @param keyword
     *        关键字（标题/摘要模糊匹配）
     * @param type
     *        内容类型
     * @param tagIds
     *        标签 ID 列表
     * @return 公开内容分页结果
     */
    PageResult<ContentDomainAggregate> findPublicPage(int page, int size, String keyword, String type,
            List<String> tagIds);
}
