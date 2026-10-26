package com.drizzlepal.domains.resume.application;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.resume.application.command.CreateResumeCommand;
import com.drizzlepal.domains.resume.application.command.UpdateResumeCommand;
import com.drizzlepal.domains.resume.application.query.ResumeQuery;
import com.drizzlepal.domains.resume.application.result.ResumeResult;

/** 简历应用服务。 */
public interface ResumeService extends ApplicationService {

    ResumeResult create(CreateResumeCommand command, String ownerId);

    ResumeResult update(UpdateResumeCommand command, String ownerId);

    ResumeResult findById(String id, String ownerId);

    PageResult<ResumeResult> page(ResumeQuery query, String ownerId);

    void delete(String id, String ownerId);

    void replaceSkills(String resumeId, List<String> skillIds, String ownerId);

    void replaceProjects(String resumeId, List<String> projectIds, String ownerId);

}
