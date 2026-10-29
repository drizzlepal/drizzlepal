package com.drizzlepal.domains.resume.application.service;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.resume.application.dto.CreateProjectAppDto;
import com.drizzlepal.domains.resume.application.dto.ProjectAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateProjectAppDto;

/** 项目经历应用服务。 */
public interface ProjectAppService extends ApplicationService {

    ProjectAppDto create(CreateProjectAppDto command, String ownerId);

    ProjectAppDto update(UpdateProjectAppDto command, String ownerId);

    void delete(String id, String ownerId);

    List<ProjectAppDto> list(String ownerId);

}
