package com.drizzlepal.domains.resume.application.service;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.resume.application.dto.CreateTemplateAppDto;
import com.drizzlepal.domains.resume.application.dto.TemplateAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateTemplateAppDto;

/** 简历模板应用服务（内置 + 自定义模板）。 */
public interface TemplateAppService extends ApplicationService {

    /** 查找模板列表。 */
    List<TemplateAppDto> list(String ownerId);

    /** 创建模板。 */
    TemplateAppDto create(CreateTemplateAppDto command, String ownerId);

    /** 更新模板。 */
    TemplateAppDto update(UpdateTemplateAppDto command, String ownerId);

    /** 按 ID 删除模板。 */
    void delete(String id, String ownerId);

}
