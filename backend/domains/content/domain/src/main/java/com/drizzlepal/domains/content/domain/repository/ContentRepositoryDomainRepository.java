package com.drizzlepal.domains.content.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.content.domain.model.aggregate.ContentDomainAggregate;
import com.drizzlepal.domains.content.domain.model.enums.ContentSortDomainEnum;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIdDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

public interface ContentRepositoryDomainRepository extends DomainRepository {

    /** 保存内容。 */
    ContentDomainAggregate save(ContentDomainAggregate content);

    /**
     * 创建保存：同一属主、相同内容指纹且在时间窗口内的并发/重复提交复用已存在内容。
     *
     * @param content
     *        待创建内容
     * @param duplicateSince
     *        重复判定窗口起点（created_at 不早于该时间视为重复）
     * @return 新创建的内容，或命中的已有内容
     */
    ContentDomainAggregate saveWithCreateDedupe(ContentDomainAggregate content, java.time.LocalDateTime duplicateSince);

    /** 原子自增内容热度（阅览计数）：仅更新 heat_score 一列，不整行保存、不触碰 updated_at/updated_by。
     *
     * @param id
     *        内容标识
     */
    void increaseHeatScore(ContentIdDomainValueObj id);

    /** 登录用户阅览计数（「费曼学习法」排序的个性化指标）：无记录则记 1 次，已有则原子自增。
     *
     * @param id
     *        内容标识
     * @param userId
     *        用户标识（匿名阅览不记录，由调用方保证）
     */
    void increaseUserRead(ContentIdDomainValueObj id, String userId);

    /** 按 ID 查找内容。 */
    Optional<ContentDomainAggregate> findById(ContentIdDomainValueObj id);

    /**
     * 按属主与创建幂等键查找活跃内容（创建接口幂等重放）。
     *
     * @param ownerId
     *        属主 ID
     * @param idempotencyKey
     *        创建幂等键
     * @return 已创建的内容
     */
    Optional<ContentDomainAggregate> findByOwnerIdAndIdempotencyKey(String ownerId, String idempotencyKey);

    /** 按 ID 删除内容。 */
    void deleteById(ContentIdDomainValueObj id);

    /** 按 ID 批量查找内容。 */
    List<ContentDomainAggregate> findByIds(List<ContentIdDomainValueObj> ids);

    /** 分页查询内容。 */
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
     * @param sort
     *        排序策略（FEYNMAN 需登录 readerId，未登录回退热度）
     * @param readerId
     *        当前登录用户标识（匿名为 null，仅费曼学习法排序使用）
     * @return 公开内容分页结果
     */
    PageResult<ContentDomainAggregate> findPublicPage(int page, int size, String keyword, String type,
            List<String> tagIds, ContentSortDomainEnum sort, String readerId);
}
