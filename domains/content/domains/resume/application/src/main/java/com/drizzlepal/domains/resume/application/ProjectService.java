package com.drizzlepal.domains.resume.application;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.resume.application.command.CreateProjectCommand;
import com.drizzlepal.domains.resume.application.command.UpdateProjectCommand;
import com.drizzlepal.domains.resume.application.result.ProjectResult;

/** 项目经历应用服务。 */
public interface ProjectService extends ApplicationService {

    ProjectResult create(CreateProjectCommand command, String ownerId);

    ProjectResult update(UpdateProjectCommand command, String ownerId);

    void delete(String id, String ownerId);

    List<ProjectResult> list(String ownerId);

}
