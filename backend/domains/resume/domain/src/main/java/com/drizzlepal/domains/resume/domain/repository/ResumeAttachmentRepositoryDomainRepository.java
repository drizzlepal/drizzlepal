package com.drizzlepal.domains.resume.domain.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeAttachmentDomainValueObj;

/** 简历附件仓储契约。 */
public interface ResumeAttachmentRepositoryDomainRepository extends DomainRepository {

    /**
     * 保存简历附件元数据。
     *
     * @param attachment 简历附件元数据
     * @return 保存后的简历附件元数据（含生成的 ID 等）
     */
    ResumeAttachmentDomainValueObj save(ResumeAttachmentDomainValueObj attachment);

    /**
     * 根据 ID 查找简历附件。
     *
     * @param id 附件 ID
     * @return 简历附件元数据，不存在则返回空
     */
    Optional<ResumeAttachmentDomainValueObj> findById(String id);

    /**
     * 根据简历 ID 查找所有附件。
     *
     * @param resumeId 简历 ID
     * @return 附件列表
     */
    List<ResumeAttachmentDomainValueObj> findByResumeId(String resumeId);

    /**
     * 根据简历 ID 和文件类型查找附件。
     *
     * @param resumeId   简历 ID
     * @param mimeTypes  MIME 类型集合
     * @return 附件列表
     */
    List<ResumeAttachmentDomainValueObj> findByResumeIdAndMimeTypes(String resumeId, Set<String> mimeTypes);

    /**
     * 根据简历 ID 和关联的 PDF 附件 ID 查找源附件。
     *
     * @param pdfAttachmentId PDF 附件 ID
     * @return 源附件列表
     */
    List<ResumeAttachmentDomainValueObj> findByPdfAttachmentId(String pdfAttachmentId);

    /**
     * 更新附件归档状态。
     *
     * @param id        附件 ID
     * @param archived  是否归档
     * @param archivedAt 归档时间
     * @param purgeAt   彻底删除时限
     */
    void updateArchivedStatus(String id, Boolean archived, LocalDateTime archivedAt, LocalDateTime purgeAt);

    /**
     * 更新附件的 PDF 关联 ID。
     *
     * @param id            源附件 ID
     * @param pdfAttachmentId 关联的 PDF 附件 ID
     */
    void updatePdfAttachmentId(String id, String pdfAttachmentId);

    /**
     * 删除附件元数据。
     *
     * @param id 附件 ID
     */
    void deleteById(String id);

    /**
     * 分页查询附件（管理端用）。
     *
     * @param page      页码
     * @param size      页大小
     * @param keyword   关键字（文件名/简历标题）
     * @param kind      附件类型
     * @param archived  是否归档
     * @param resumeIds 简历 ID 集合（权限范围）
     * @return 分页结果
     */
    PageResult<ResumeAttachmentDomainValueObj> findPage(int page, int size, String keyword, String kind,
            Boolean archived, Set<String> resumeIds, Pageable pageable);

}