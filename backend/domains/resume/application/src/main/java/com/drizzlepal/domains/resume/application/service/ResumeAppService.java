package com.drizzlepal.domains.resume.application.service;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.resume.application.dto.CreateResumeAppDto;
import com.drizzlepal.domains.resume.application.dto.ResumeAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateResumeAppDto;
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

}
