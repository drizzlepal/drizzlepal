package com.drizzlepal.domains.resume.application.service;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.resume.application.dto.CreateTemplateAppDto;
import com.drizzlepal.domains.resume.application.dto.TemplateAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateTemplateAppDto;

/** 简历模板应用服务（内置 + 自定义模板）。 */
public interface TemplateAppService extends ApplicationService {

    List<TemplateAppDto> list(String ownerId);

    TemplateAppDto create(CreateTemplateAppDto command, String ownerId);

    TemplateAppDto update(UpdateTemplateAppDto command, String ownerId);

    void delete(String id, String ownerId);

}
