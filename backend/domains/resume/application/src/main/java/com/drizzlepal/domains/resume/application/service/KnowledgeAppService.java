package com.drizzlepal.domains.resume.application.service;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.resume.application.dto.CreateKnowledgeAppDto;
import com.drizzlepal.domains.resume.application.dto.KnowledgeAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateKnowledgeAppDto;

/** 知识条目应用服务。 */
public interface KnowledgeAppService extends ApplicationService {

    /** 创建知识条目。 */
    KnowledgeAppDto create(CreateKnowledgeAppDto command, String ownerId);

    /** 更新知识条目。 */
    KnowledgeAppDto update(UpdateKnowledgeAppDto command, String ownerId);

    /** 按 ID 删除知识条目。 */
    void delete(String id, String ownerId);

    /** 查找知识条目列表。 */
    List<KnowledgeAppDto> list(String keyword, String skillId, String ownerId);

}
