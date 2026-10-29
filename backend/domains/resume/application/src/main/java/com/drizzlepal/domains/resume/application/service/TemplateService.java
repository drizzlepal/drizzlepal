package com.drizzlepal.domains.resume.application.service;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.resume.application.dto.CreateTemplateCommand;
import com.drizzlepal.domains.resume.application.dto.TemplateResult;
import com.drizzlepal.domains.resume.application.dto.UpdateTemplateCommand;

/** 简历模板应用服务（内置 + 自定义模板）。 */
public interface TemplateService extends ApplicationService {

    List<TemplateResult> list(String ownerId);

    TemplateResult create(CreateTemplateCommand command, String ownerId);

    TemplateResult update(UpdateTemplateCommand command, String ownerId);

    void delete(String id, String ownerId);

}
