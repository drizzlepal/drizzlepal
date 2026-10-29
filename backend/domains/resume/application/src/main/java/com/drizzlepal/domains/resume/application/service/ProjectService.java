package com.drizzlepal.domains.resume.application.service;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.resume.application.dto.CreateProjectCommand;
import com.drizzlepal.domains.resume.application.dto.ProjectResult;
import com.drizzlepal.domains.resume.application.dto.UpdateProjectCommand;

/** 项目经历应用服务。 */
public interface ProjectService extends ApplicationService {

    ProjectResult create(CreateProjectCommand command, String ownerId);

    ProjectResult update(UpdateProjectCommand command, String ownerId);

    void delete(String id, String ownerId);

    List<ProjectResult> list(String ownerId);

}
