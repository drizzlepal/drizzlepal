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

    ResumeAppDto create(CreateResumeAppDto command, String ownerId);

    ResumeAppDto update(UpdateResumeAppDto command, String ownerId);

    ResumeAppDto findById(String id, String ownerId);

    PageResult<ResumeAppDto> page(ResumeQueryAppModel query, String ownerId);

    void delete(String id, String ownerId);

    void replaceSkills(String resumeId, List<String> skillIds, String ownerId);

    void replaceProjects(String resumeId, List<String> projectIds, String ownerId);

}
