package com.drizzlepal.domains.resume.application.service;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.resume.application.dto.CreateKnowledgeAppDto;
import com.drizzlepal.domains.resume.application.dto.KnowledgeAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateKnowledgeAppDto;

/** 知识条目应用服务。 */
public interface KnowledgeAppService extends ApplicationService {

    KnowledgeAppDto create(CreateKnowledgeAppDto command, String ownerId);

    KnowledgeAppDto update(UpdateKnowledgeAppDto command, String ownerId);

    void delete(String id, String ownerId);

    List<KnowledgeAppDto> list(String keyword, String skillId, String ownerId);

}
