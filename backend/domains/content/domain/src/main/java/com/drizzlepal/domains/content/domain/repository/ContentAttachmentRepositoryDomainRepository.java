package com.drizzlepal.domains.content.domain.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentAttachmentDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

public interface ContentAttachmentRepositoryDomainRepository extends DomainRepository {

    /** 保存附件元数据。 */
    ContentAttachmentDomainValueObj save(ContentAttachmentDomainValueObj attachment);

    /** 按 ID 查找附件。 */
    Optional<ContentAttachmentDomainValueObj> findById(String id);

    /** 按内容 ID 查找附件列表。 */
    List<ContentAttachmentDomainValueObj> findByContentId(String contentId);

    /** 按 ID 删除附件。 */
    void deleteById(String id);

    /**
     * 分页查询附件（附件管理页使用），支持关键字匹配文件名、类型与归档筛选、排序。
     *
     * @param page
     *        页码（从 1 开始）
     * @param size
     *        每页大小
     * @param keyword
     *        关键字（匹配文件名，大小写不敏感；可为 null）
     * @param kind
     *        附件类型（如 IMAGE/VIDEO/DOC，可为 null）
     * @param archived
     *        是否归档（可为 null）
     * @param contentIds
     *        关联内容 ID 集合（用于关键字匹配内容标题后传入，可为 null/空）
     * @param sortBy
     *        排序字段（sizeBytes/createdAt，可为 null 则按 created_at 降序）
     * @param asc
     *        是否升序
     * @return 分页结果
     */
    PageResult<ContentAttachmentDomainValueObj> findPage(int page, int size, String keyword, String kind,
            Boolean archived, List<String> contentIds, String sortBy, boolean asc);

    /**
     * 将附件标记为归档（不物理删除 MinIO 对象，30 天内可恢复）。
     *
     * @param id
     *        附件标识
     * @param archivedAt
     *        归档时间
     * @param purgeAt
     *        彻底删除时限
     */
    void archiveById(String id, LocalDateTime archivedAt, LocalDateTime purgeAt);

    /**
     * 恢复已归档的附件，取消归档标记。
     *
     * @param id
     *        附件标识
     */
    void restoreById(String id);

    /**
     * 查询所有附件（附件管理页使用）。
     */
    List<ContentAttachmentDomainValueObj> findAll();

    /**
     * 查询所有已归档附件。
     */
    List<ContentAttachmentDomainValueObj> findArchived();

    /**
     * 查询已到彻底删除时限的归档附件。
     *
     * @param before
     *        时限截止时间（purgeAt <= before 者将被清理）
     */
    List<ContentAttachmentDomainValueObj> findPurgeDue(LocalDateTime before);

}
