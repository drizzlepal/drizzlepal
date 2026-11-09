package com.drizzlepal.domains.resume.application.service;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.resume.application.dto.CreateProjectAppDto;
import com.drizzlepal.domains.resume.application.dto.ProjectAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateProjectAppDto;

/** 项目经历应用服务。 */
public interface ProjectAppService extends ApplicationService {

    /** 创建项目经历。 */
    ProjectAppDto create(CreateProjectAppDto command, String ownerId);

    /** 更新项目经历。 */
    ProjectAppDto update(UpdateProjectAppDto command, String ownerId);

    /** 按 ID 删除项目经历。 */
    void delete(String id, String ownerId);

    /** 查找项目经历列表。 */
    List<ProjectAppDto> list(String ownerId);

}
