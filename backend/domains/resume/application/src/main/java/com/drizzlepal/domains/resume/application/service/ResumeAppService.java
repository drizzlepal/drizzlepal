package com.drizzlepal.domains.resume.application.service;

import java.io.InputStream;
import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.resume.application.dto.CreateResumeAppDto;
import com.drizzlepal.domains.resume.application.dto.ResumeAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateResumeAppDto;
import com.drizzlepal.domains.resume.application.dto.ResumeAttachmentAppDto;
import com.drizzlepal.domains.resume.application.model.ResumeQueryAppModel;

/** 简历应用服务。 */
public interface ResumeAppService extends ApplicationService {

    /** 创建简历。 */
    ResumeAppDto create(CreateResumeAppDto command, String ownerId);

    /** 更新简历。 */
    ResumeAppDto update(UpdateResumeAppDto command, String ownerId);

    /** 按 ID 查找简历。 */
    ResumeAppDto findById(String id, String ownerId);

    /** 分页查询简历。 */
    PageResult<ResumeAppDto> page(ResumeQueryAppModel query, String ownerId);

    /** 按 ID 删除简历。 */
    void delete(String id, String ownerId);

    /** 替换技能关联。 */
    void replaceSkills(String resumeId, List<String> skillIds, String ownerId);

    /** 替换项目关联。 */
    void replaceProjects(String resumeId, List<String> projectIds, String ownerId);

    /** 上传简历附件（支持 PDF/Word，Word 自动转 PDF）。 */
    ResumeAttachmentAppDto uploadAttachment(String resumeId, String ownerId, String fileName, String contentType,
            long size, InputStream inputStream);

    /** 获取简历附件列表。 */
    List<ResumeAttachmentAppDto> listAttachments(String resumeId, String ownerId);

    /** 获取附件访问 URL。 */
    String getAttachmentUrl(String resumeId, String attachmentId, String ownerId);

    /** 删除附件。 */
    void deleteAttachment(String resumeId, String attachmentId, String ownerId);

}
