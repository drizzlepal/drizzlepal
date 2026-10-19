package com.drizzlepal.domains.content.domain.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.content.domain.model.valueobject.ContentAttachment;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

public interface ContentAttachmentRepository extends DomainRepository {

    ContentAttachment save(ContentAttachment attachment);

    Optional<ContentAttachment> findById(String id);

    List<ContentAttachment> findByContentId(String contentId);

    void deleteById(String id);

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
    List<ContentAttachment> findAll();

    /**
     * 查询所有已归档附件。
     */
    List<ContentAttachment> findArchived();

    /**
     * 查询已到彻底删除时限的归档附件。
     *
     * @param before
     *        时限截止时间（purgeAt <= before 者将被清理）
     */
    List<ContentAttachment> findPurgeDue(LocalDateTime before);

}
